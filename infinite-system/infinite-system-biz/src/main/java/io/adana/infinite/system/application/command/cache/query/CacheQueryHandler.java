package io.adana.infinite.system.application.command.cache.query;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceDetailDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyBrowseReqDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyPageDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheValuePreviewDTO;
import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import io.adana.infinite.system.application.command.cache.CacheNodeProxy;
import io.adana.infinite.system.application.command.cache.CacheValueMasker;
import io.adana.infinite.system.dto.query.CacheInstancePageQuery;
import io.adana.infinite.system.dto.query.CacheKeyBrowseQuery;
import io.adana.infinite.system.dto.query.CacheStatHistoryQuery;
import io.adana.infinite.system.dto.query.CacheValuePreviewQuery;
import io.adana.infinite.system.dto.response.CacheInstanceResponse;
import io.adana.infinite.system.dto.response.CacheStatHistoryResponse;
import io.adana.infinite.system.infrastructure.mapper.CacheInstanceMapper;
import io.adana.infinite.system.infrastructure.mapper.CacheStatMapper;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheInstanceEntity;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheStatEntity;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 缓存监控查询处理器：本地库查询 + 节点实时代理 + 值脱敏 + 预览审计。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheQueryHandler {

    private final CacheInstanceMapper instanceMapper;
    private final CacheStatMapper statMapper;
    private final CacheNodeProxy nodeProxy;

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            check = false)
    private OperateLogCommonApi operateLogApi;

    public PageResult<CacheInstanceResponse> findInstancePage(CacheInstancePageQuery query) {
        return PageResult.of(instanceMapper.findPage(query), this::toResponse);
    }

    public List<String> findApps() {
        return instanceMapper.findApps();
    }

    public CacheInstanceDetailDTO getInstanceDetail(Long id) {
        CacheInstanceEntity entity = findOrThrow(id);
        return nodeProxy.getInstanceDetail(
                entity.getAppName(), entity.getGroupName(), entity.getCacheName());
    }

    public List<CacheStatHistoryResponse> findStatHistory(CacheStatHistoryQuery query) {
        return statMapper.findHistory(query).stream().map(this::toHistoryResponse).toList();
    }

    public CacheKeyPageDTO browseKeys(CacheKeyBrowseQuery query) {
        CacheInstanceEntity entity = findOrThrow(query.getInstanceId());
        CacheKeyBrowseReqDTO req = new CacheKeyBrowseReqDTO();
        req.setGroup(entity.getGroupName());
        req.setCacheName(entity.getCacheName());
        req.setPattern(query.getPattern());
        req.setCursor(query.getCursor());
        req.setLimit(query.getLimit());
        req.setLocal(query.getLocal());
        return nodeProxy.browseKeys(entity.getAppName(), req);
    }

    public CacheValuePreviewDTO previewValue(CacheValuePreviewQuery query) {
        CacheInstanceEntity entity = findOrThrow(query.getInstanceId());
        CacheValuePreviewDTO preview =
                nodeProxy.previewValue(
                        entity.getAppName(),
                        entity.getGroupName(),
                        entity.getCacheName(),
                        query.getKey());
        // 管理端二次脱敏（节点侧只做解码渲染，不做脱敏）
        if (preview != null && preview.getValueJson() != null) {
            preview.setValueJson(CacheValueMasker.mask(preview.getValueJson()));
        }
        recordPreviewAudit(entity, query.getKey());
        return preview;
    }

    private CacheInstanceEntity findOrThrow(Long id) {
        CacheInstanceEntity entity = instanceMapper.selectOneById(id);
        if (entity == null) {
            throw new ServerException("缓存实例记录不存在: " + id);
        }
        return entity;
    }

    /** 预览审计：记录谁在哪个实例上查看了哪个 key（尽力而为，失败不影响预览） */
    private void recordPreviewAudit(CacheInstanceEntity entity, String key) {
        try {
            LoginUser loginUser = SecurityFrameworkUtil.getLoginUser();
            if (loginUser == null) {
                return;
            }
            OperateLogCreateReqDTO dto = new OperateLogCreateReqDTO();
            dto.setUserId(loginUser.getId());
            dto.setUserType(loginUser.getUserType());
            dto.setType("cache-monitor");
            dto.setSubType("key-preview");
            dto.setBizId(entity.getId());
            dto.setAction(
                    "预览缓存值: "
                            + entity.getAppName()
                            + "/"
                            + entity.getGroupName()
                            + "/"
                            + entity.getCacheName()
                            + " key="
                            + key);
            dto.setExtra("{\"key\":\"" + key.replace("\"", "\\\"") + "\"}");
            HttpServletRequest request = currentRequest();
            dto.setRequestMethod(request != null ? request.getMethod() : "POST");
            dto.setRequestUrl(
                    request != null ? request.getRequestURI() : "/system/cache/query/keys/preview");
            dto.setUserIp(request != null ? request.getRemoteAddr() : "unknown");
            dto.setUserAgent(
                    request != null ? String.valueOf(request.getHeader("User-Agent")) : "unknown");
            operateLogApi.createOperateLog(dto);
        } catch (Throwable e) {
            log.warn("[cache-monitor] record preview audit fail: {}", e.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private CacheInstanceResponse toResponse(CacheInstanceEntity entity) {
        return CacheInstanceResponse.builder()
                .id(entity.getId())
                .appName(entity.getAppName())
                .instanceId(entity.getInstanceId())
                .tenantId(entity.getTenantId())
                .groupName(entity.getGroupName())
                .cacheName(entity.getCacheName())
                .cacheType(entity.getCacheType())
                .clientType(entity.getClientType())
                .keyPrefix(entity.getKeyPrefix())
                .expireMs(entity.getExpireMs())
                .status(entity.getStatus())
                .lastHeartbeat(entity.getLastHeartbeat())
                .createTime(entity.getCreateTime())
                .build();
    }

    private CacheStatHistoryResponse toHistoryResponse(CacheStatEntity entity) {
        return CacheStatHistoryResponse.builder()
                .instanceId(entity.getInstanceId())
                .statStart(entity.getStatStart())
                .statEnd(entity.getStatEnd())
                .hitRate(entity.getHitRate())
                .qps(entity.getQps())
                .putTps(entity.getPutTps())
                .avgGetTime(entity.getAvgGetTime())
                .avgPutTime(entity.getAvgPutTime())
                .getHitCount(entity.getGetHit())
                .getMissCount(entity.getGetMiss())
                .getExpireCount(entity.getGetExpire())
                .getFailCount(entity.getGetFail())
                .putSuccessCount(entity.getPutSuccess())
                .putFailCount(entity.getPutFail())
                .build();
    }
}
