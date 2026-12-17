package io.adana.infinite.system.application.command.cache;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.cache.dto.CacheConfigOverrideDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheOverrideApplyReqDTO;
import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import io.adana.infinite.system.dto.query.CacheConfigResetReq;
import io.adana.infinite.system.dto.query.CacheConfigUpdateReq;
import io.adana.infinite.system.infrastructure.mapper.CacheConfigOverrideMapper;
import io.adana.infinite.system.infrastructure.mapper.CacheInstanceMapper;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheConfigOverrideEntity;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheInstanceEntity;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 缓存参数覆盖写处理器（P2）：持久化 → 推送节点（广播同步其余节点）→ 审计。
 *
 * <p>推送失败不回滚：覆盖已持久化，节点心跳全量拉取自愈。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheConfigCommandHandler {

    private final CacheConfigOverrideMapper overrideMapper;
    private final CacheInstanceMapper instanceMapper;
    private final CacheNodeProxy nodeProxy;

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            check = false)
    private OperateLogCommonApi operateLogApi;

    public Boolean handleUpdate(CacheConfigUpdateReq req) {
        CacheInstanceEntity instance = findInstance(req.getInstanceId());
        CacheConfigOverrideEntity entity =
                overrideMapper.findByUnique(
                        instance.getAppName(), instance.getGroupName(), instance.getCacheName());
        boolean creating = entity == null;
        if (creating) {
            entity = new CacheConfigOverrideEntity();
            entity.setAppName(instance.getAppName());
            entity.setGroupName(instance.getGroupName());
            entity.setCacheName(instance.getCacheName());
        }
        if (req.getExpireMs() != null) {
            if (req.getExpireMs() <= 0) {
                throw new ServerException("过期时间必须为正数(ms)");
            }
            entity.setExpireMs(req.getExpireMs());
        }
        if (req.getCacheNullValue() != null) {
            entity.setCacheNullValue(req.getCacheNullValue());
        }
        if (req.getPenetrationProtect() != null) {
            entity.setPenetrationProtect(req.getPenetrationProtect());
        }
        if (req.getPenetrationProtectTimeoutMs() != null) {
            entity.setPenetrationProtectTimeoutMs(req.getPenetrationProtectTimeoutMs());
        }
        if (req.getEnabled() != null) {
            entity.setEnabled(req.getEnabled());
        }
        if (creating) {
            overrideMapper.insert(entity);
        } else {
            overrideMapper.update(entity);
        }
        pushToNodes(instance.getAppName());
        recordAudit(instance, "config-update", "更新缓存参数覆盖: " + describe(req));
        return true;
    }

    public Boolean handleReset(CacheConfigResetReq req) {
        CacheInstanceEntity instance = findInstance(req.getInstanceId());
        CacheConfigOverrideEntity entity =
                overrideMapper.findByUnique(
                        instance.getAppName(), instance.getGroupName(), instance.getCacheName());
        if (entity != null) {
            overrideMapper.deleteById(entity.getId());
        }
        pushToNodes(instance.getAppName());
        recordAudit(instance, "config-reset", "重置缓存参数覆盖为基线");
        return true;
    }

    /** 推送应用级覆盖全量清单到节点（任一节点接收后广播其余节点） */
    private void pushToNodes(String appName) {
        try {
            CacheOverrideApplyReqDTO req = new CacheOverrideApplyReqDTO();
            req.setAppName(appName);
            req.setOverrides(listOverrides(appName));
            req.setBroadcast(true);
            nodeProxy.applyOverrides(appName, req);
        } catch (Throwable e) {
            log.warn(
                    "[cache-monitor] push overrides fail (nodes will self-heal on heartbeat): app={}, {}",
                    appName,
                    e.getMessage());
        }
    }

    public List<CacheConfigOverrideDTO> listOverrides(String appName) {
        return overrideMapper.findByApp(appName).stream().map(this::toDto).toList();
    }

    private CacheConfigOverrideDTO toDto(CacheConfigOverrideEntity entity) {
        CacheConfigOverrideDTO dto = new CacheConfigOverrideDTO();
        dto.setGroup(entity.getGroupName());
        dto.setCacheName(entity.getCacheName());
        dto.setExpireMs(entity.getExpireMs());
        dto.setCacheNullValue(entity.getCacheNullValue());
        dto.setPenetrationProtect(entity.getPenetrationProtect());
        dto.setPenetrationProtectTimeoutMs(entity.getPenetrationProtectTimeoutMs());
        dto.setEnabled(entity.getEnabled());
        return dto;
    }

    private CacheInstanceEntity findInstance(Long id) {
        CacheInstanceEntity entity = instanceMapper.selectOneById(id);
        if (entity == null) {
            throw new ServerException("缓存实例记录不存在: " + id);
        }
        return entity;
    }

    private String describe(CacheConfigUpdateReq req) {
        StringBuilder sb = new StringBuilder();
        if (req.getExpireMs() != null) {
            sb.append("expireMs=").append(req.getExpireMs()).append(' ');
        }
        if (req.getCacheNullValue() != null) {
            sb.append("cacheNullValue=").append(req.getCacheNullValue()).append(' ');
        }
        if (req.getPenetrationProtect() != null) {
            sb.append("penetrationProtect=").append(req.getPenetrationProtect()).append(' ');
        }
        if (req.getPenetrationProtectTimeoutMs() != null) {
            sb.append("protectTimeoutMs=").append(req.getPenetrationProtectTimeoutMs()).append(' ');
        }
        if (req.getEnabled() != null) {
            sb.append("enabled=").append(req.getEnabled()).append(' ');
        }
        return sb.toString().trim();
    }

    private void recordAudit(CacheInstanceEntity instance, String subType, String action) {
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
            dto.setBizId(instance.getId());
            dto.setAction(
                    action
                            + " @ "
                            + instance.getAppName()
                            + "/"
                            + instance.getGroupName()
                            + "/"
                            + instance.getCacheName());
            HttpServletRequest request = currentRequest();
            dto.setRequestMethod(request != null ? request.getMethod() : "POST");
            dto.setRequestUrl(request != null ? request.getRequestURI() : "/system/cache/config");
            dto.setUserIp(request != null ? request.getRemoteAddr() : "unknown");
            dto.setUserAgent(
                    request != null ? String.valueOf(request.getHeader("User-Agent")) : "unknown");
            operateLogApi.createOperateLog(dto);
        } catch (Throwable e) {
            log.warn("[cache-monitor] record config audit fail: {}", e.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }
}
