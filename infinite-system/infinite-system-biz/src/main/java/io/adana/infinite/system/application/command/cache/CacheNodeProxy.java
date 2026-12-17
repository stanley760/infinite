package io.adana.infinite.system.application.command.cache;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.cache.CacheNodeAdminApi;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceDetailDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyBrowseReqDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyPageDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheValuePreviewDTO;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ReferenceConfig;
import org.springframework.stereotype.Component;

/**
 * 缓存节点代理：按目标应用名编程式创建 Dubbo 引用（group=应用名），调用业务节点的只读查询 API。
 *
 * @author stanley
 */
@Slf4j
@Component
public class CacheNodeProxy {

    private final ConcurrentHashMap<String, ReferenceConfig<CacheNodeAdminApi>> references =
            new ConcurrentHashMap<>();

    public CacheInstanceDetailDTO getInstanceDetail(
            String appName, String group, String cacheName) {
        return call(appName, () -> api(appName).getInstanceDetail(group, cacheName));
    }

    public CacheKeyPageDTO browseKeys(String appName, CacheKeyBrowseReqDTO req) {
        return call(appName, () -> api(appName).browseKeys(req));
    }

    public CacheValuePreviewDTO previewValue(
            String appName, String group, String cacheName, String key) {
        return call(appName, () -> api(appName).previewValue(group, cacheName, key));
    }

    /** 推送覆盖全量清单（P2）；节点接收后按需广播其余节点 */
    public Boolean applyOverrides(
            String appName,
            io.adana.infinite.framework.common.system.cache.dto.CacheOverrideApplyReqDTO req) {
        return call(appName, () -> api(appName).applyOverrides(req));
    }

    /** 推送治理策略全量清单（P3）；节点接收后按需广播其余节点 */
    public Boolean applyPolicies(
            String appName,
            io.adana.infinite.framework.common.system.cache.dto.CachePolicyApplyReqDTO req) {
        return call(appName, () -> api(appName).applyPolicies(req));
    }

    private <T> T call(String appName, NodeCall<T> callable) {
        try {
            BaseResponse<T> response = callable.invoke();
            response.checkError();
            return response.getData();
        } catch (ServerException e) {
            throw e;
        } catch (Throwable e) {
            log.warn("[cache-monitor] node call fail, app={}: {}", appName, e.getMessage());
            throw new ServerException("缓存节点调用失败（实例可能已离线）: " + e.getMessage());
        }
    }

    private CacheNodeAdminApi api(String appName) {
        return references
                .computeIfAbsent(
                        appName,
                        name -> {
                            ReferenceConfig<CacheNodeAdminApi> reference = new ReferenceConfig<>();
                            reference.setInterface(CacheNodeAdminApi.class);
                            reference.setVersion(CacheNodeAdminApi.VERSION);
                            reference.setGroup(name);
                            reference.setCheck(false);
                            reference.setTimeout(3000);
                            reference.setRetries(0);
                            return reference;
                        })
                .get();
    }

    @FunctionalInterface
    private interface NodeCall<T> {
        BaseResponse<T> invoke();
    }
}
