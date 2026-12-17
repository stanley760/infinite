package io.adana.infinite.framework.cache.admin.rpc;

import io.adana.infinite.framework.cache.admin.service.CacheNodeAdminService;
import io.adana.infinite.framework.common.system.cache.CacheNodeAdminApi;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ServiceConfig;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

/**
 * 将节点查询服务以 Dubbo 导出，group = 应用名，供 system 管理端按应用名代理调用。
 *
 * <p>编程式导出（而非 @DubboService 注解），避免依赖应用侧的 Dubbo 包扫描路径。
 *
 * @author stanley
 */
@Slf4j
public class DubboNodeExporter {

    private final CacheNodeAdminService nodeAdminService;
    private final String appName;

    private ServiceConfig<CacheNodeAdminApi> serviceConfig;

    public DubboNodeExporter(CacheNodeAdminService nodeAdminService, String appName) {
        this.nodeAdminService = nodeAdminService;
        this.appName = appName;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void export() {
        try {
            serviceConfig = new ServiceConfig<>();
            serviceConfig.setInterface(CacheNodeAdminApi.class);
            serviceConfig.setRef(nodeAdminService);
            serviceConfig.setVersion(CacheNodeAdminApi.VERSION);
            serviceConfig.setGroup(appName);
            serviceConfig.export();
            log.info(
                    "[cache-admin] CacheNodeAdminApi exported, group={}, version={}",
                    appName,
                    CacheNodeAdminApi.VERSION);
        } catch (Throwable e) {
            log.error("[cache-admin] export CacheNodeAdminApi fail", e);
        }
    }

    @PreDestroy
    public void unexport() {
        if (serviceConfig != null) {
            try {
                serviceConfig.unexport();
            } catch (Throwable e) {
                log.warn("[cache-admin] unexport fail: {}", e.getMessage());
            }
        }
    }
}
