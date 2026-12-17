package io.adana.infinite.system.application.command.cache;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.cache.dto.CacheNamespacePolicyDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheNamespaceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CachePolicyApplyReqDTO;
import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import io.adana.infinite.system.dto.query.CacheGovernanceModeReq;
import io.adana.infinite.system.dto.query.CacheNamespaceIdReq;
import io.adana.infinite.system.dto.query.CacheNamespaceRejectReq;
import io.adana.infinite.system.dto.response.CacheNamespaceResponse;
import io.adana.infinite.system.infrastructure.mapper.CacheGovernanceModeMapper;
import io.adana.infinite.system.infrastructure.mapper.CacheNamespaceMapper;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheGovernanceModeEntity;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheNamespaceEntity;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 缓存治理写处理器（P3）：注册 upsert / 审批状态机 / 模式切换 → 推送节点 → 审计。
 *
 * <p>状态机：0待审批 → 1已批准 / 2已拒绝；已批准 ↔ 3已禁用；拒绝后可重新批准。 推送失败不回滚，节点心跳自愈。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheGovernanceCommandHandler {

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_APPROVED = 1;
    public static final int STATUS_REJECTED = 2;
    public static final int STATUS_DISABLED = 3;

    public static final String MODE_OBSERVE = "OBSERVE";
    public static final String MODE_ENFORCE = "ENFORCE";

    private final CacheNamespaceMapper namespaceMapper;
    private final CacheGovernanceModeMapper modeMapper;
    private final CacheNodeProxy nodeProxy;

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            check = false)
    private OperateLogCommonApi operateLogApi;

    /** 节点注册上报：新命名空间待审批，已存在保留状态 */
    public Boolean handleRegister(CacheNamespaceRegisterDTO dto) {
        if (dto.getNamespaces() == null) {
            return true;
        }
        for (CacheNamespacePolicyDTO ns : dto.getNamespaces()) {
            try {
                CacheNamespaceEntity existing =
                        namespaceMapper.findByUnique(
                                dto.getAppName(), ns.getGroup(), ns.getCacheName());
                if (existing == null) {
                    CacheNamespaceEntity entity = new CacheNamespaceEntity();
                    entity.setAppName(dto.getAppName());
                    entity.setGroupName(ns.getGroup());
                    entity.setCacheName(ns.getCacheName());
                    entity.setStatus(STATUS_PENDING);
                    namespaceMapper.insert(entity);
                }
            } catch (Exception e) {
                log.warn(
                        "[cache-monitor] register namespace fail: app={}, {}/{}",
                        dto.getAppName(),
                        ns.getGroup(),
                        ns.getCacheName(),
                        e);
            }
        }
        return true;
    }

    public Boolean handleApprove(CacheNamespaceIdReq req) {
        return changeStatus(req.getId(), STATUS_APPROVED, null, "namespace-approve", "批准缓存命名空间");
    }

    public Boolean handleReject(CacheNamespaceRejectReq req) {
        return changeStatus(
                req.getId(), STATUS_REJECTED, req.getRemark(), "namespace-reject", "拒绝缓存命名空间");
    }

    public Boolean handleDisable(CacheNamespaceIdReq req) {
        return changeStatus(req.getId(), STATUS_DISABLED, null, "namespace-disable", "禁用缓存命名空间");
    }

    public Boolean handleEnable(CacheNamespaceIdReq req) {
        return changeStatus(req.getId(), STATUS_APPROVED, null, "namespace-enable", "启用缓存命名空间");
    }

    public Boolean handleMode(CacheGovernanceModeReq req) {
        if (!MODE_OBSERVE.equals(req.getMode()) && !MODE_ENFORCE.equals(req.getMode())) {
            throw new ServerException("治理模式仅支持 OBSERVE / ENFORCE");
        }
        CacheGovernanceModeEntity entity = modeMapper.findByApp(req.getAppName());
        if (entity == null) {
            entity = new CacheGovernanceModeEntity();
            entity.setAppName(req.getAppName());
            entity.setMode(req.getMode());
            modeMapper.insert(entity);
        } else {
            entity.setMode(req.getMode());
            modeMapper.update(entity);
        }
        pushToNodes(req.getAppName());
        recordAudit(null, "governance-mode", "切换治理模式为 " + req.getMode() + " @ " + req.getAppName());
        return true;
    }

    private Boolean changeStatus(
            Long id, int status, String remark, String subType, String action) {
        CacheNamespaceEntity entity = namespaceMapper.selectOneById(id);
        if (entity == null) {
            throw new ServerException("命名空间记录不存在: " + id);
        }
        entity.setStatus(status);
        entity.setRemark(remark);
        LoginUser loginUser = SecurityFrameworkUtil.getLoginUser();
        if (loginUser != null) {
            entity.setApproverId(loginUser.getId());
        }
        entity.setApproveTime(LocalDateTime.now());
        namespaceMapper.update(entity);
        pushToNodes(entity.getAppName());
        recordAudit(
                entity.getId(),
                subType,
                action
                        + ": "
                        + entity.getAppName()
                        + "/"
                        + entity.getGroupName()
                        + "/"
                        + entity.getCacheName()
                        + (remark != null ? " 理由=" + remark : ""));
        return true;
    }

    /** 推送应用级策略全量清单（模式+状态）到节点 */
    private void pushToNodes(String appName) {
        try {
            CachePolicyApplyReqDTO req = new CachePolicyApplyReqDTO();
            req.setAppName(appName);
            req.setMode(getMode(appName));
            req.setPolicies(listPolicies(appName));
            req.setBroadcast(true);
            nodeProxy.applyPolicies(appName, req);
        } catch (Throwable e) {
            log.warn(
                    "[cache-monitor] push policies fail (nodes will self-heal on heartbeat): app={}, {}",
                    appName,
                    e.getMessage());
        }
    }

    public String getMode(String appName) {
        CacheGovernanceModeEntity entity = modeMapper.findByApp(appName);
        return entity == null ? MODE_OBSERVE : entity.getMode();
    }

    public List<CacheNamespacePolicyDTO> listPolicies(String appName) {
        return namespaceMapper.findByApp(appName).stream()
                .map(
                        e -> {
                            CacheNamespacePolicyDTO p = new CacheNamespacePolicyDTO();
                            p.setGroup(e.getGroupName());
                            p.setCacheName(e.getCacheName());
                            p.setStatus(e.getStatus());
                            return p;
                        })
                .toList();
    }

    public List<CacheNamespaceResponse> listNamespaces(String appName) {
        return namespaceMapper.findByApp(appName).stream().map(this::toResponse).toList();
    }

    private CacheNamespaceResponse toResponse(CacheNamespaceEntity e) {
        return CacheNamespaceResponse.builder()
                .id(e.getId())
                .appName(e.getAppName())
                .groupName(e.getGroupName())
                .cacheName(e.getCacheName())
                .status(e.getStatus())
                .applyReason(e.getApplyReason())
                .approverId(e.getApproverId())
                .approveTime(e.getApproveTime())
                .remark(e.getRemark())
                .createTime(e.getCreateTime())
                .build();
    }

    private void recordAudit(Long bizId, String subType, String action) {
        try {
            LoginUser loginUser = SecurityFrameworkUtil.getLoginUser();
            if (loginUser == null) {
                return;
            }
            OperateLogCreateReqDTO dto = new OperateLogCreateReqDTO();
            dto.setUserId(loginUser.getId());
            dto.setUserType(loginUser.getUserType());
            dto.setType("cache-monitor");
            dto.setSubType(subType);
            dto.setBizId(bizId == null ? 0L : bizId);
            dto.setAction(action);
            HttpServletRequest request = currentRequest();
            dto.setRequestMethod(request != null ? request.getMethod() : "POST");
            dto.setRequestUrl(
                    request != null ? request.getRequestURI() : "/system/cache/governance");
            dto.setUserIp(request != null ? request.getRemoteAddr() : "unknown");
            dto.setUserAgent(
                    request != null ? String.valueOf(request.getHeader("User-Agent")) : "unknown");
            operateLogApi.createOperateLog(dto);
        } catch (Throwable e) {
            log.warn("[cache-monitor] record governance audit fail: {}", e.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }
}
