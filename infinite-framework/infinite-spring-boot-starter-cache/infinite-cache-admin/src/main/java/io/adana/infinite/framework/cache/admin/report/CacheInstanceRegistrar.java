package io.adana.infinite.framework.cache.admin.report;

import io.adana.infinite.framework.cache.admin.service.CacheNodeAdminService;
import io.adana.infinite.framework.cache.admin.support.CacheInstanceIdentity;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceInfoDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

/**
 * 实例注册器：启动全量注册 + 定时心跳（携带最新实例清单，覆盖运行期新建的缓存）。
 *
 * @author stanley
 */
@Slf4j
public class CacheInstanceRegistrar {

    private final CacheNodeAdminService nodeAdminService;
    private final CacheAdminTransport transport;
    private final CacheInstanceIdentity identity;
    private final int heartbeatSeconds;

    private ScheduledExecutorService scheduler;

    public CacheInstanceRegistrar(
            CacheNodeAdminService nodeAdminService,
            CacheAdminTransport transport,
            CacheInstanceIdentity identity,
            int heartbeatSeconds) {
        this.nodeAdminService = nodeAdminService;
        this.transport = transport;
        this.identity = identity;
        this.heartbeatSeconds = Math.max(30, heartbeatSeconds);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        register();
        scheduler =
                Executors.newSingleThreadScheduledExecutor(
                        r -> {
                            Thread t = new Thread(r, "cache-instance-heartbeat");
                            t.setDaemon(true);
                            return t;
                        });
        scheduler.scheduleAtFixedRate(
                this::heartbeat, heartbeatSeconds, heartbeatSeconds, TimeUnit.SECONDS);
    }

    private void register() {
        try {
            CacheInstanceRegisterDTO dto = new CacheInstanceRegisterDTO();
            dto.setAppName(identity.getAppName());
            dto.setInstanceId(identity.getInstanceId());
            dto.setTenantId(TenantContextHolder.getTenantId());
            dto.setInstances(currentInstances());
            transport.registerInstances(dto);
            log.info(
                    "[cache-admin] registered {} cache instances, app={}",
                    dto.getInstances() == null ? 0 : dto.getInstances().size(),
                    identity.getAppName());
        } catch (Throwable e) {
            log.warn("[cache-admin] register fail: {}", e.getMessage());
        }
    }

    private void heartbeat() {
        try {
            CacheHeartbeatDTO dto = new CacheHeartbeatDTO();
            dto.setAppName(identity.getAppName());
            dto.setInstanceId(identity.getInstanceId());
            dto.setTenantId(TenantContextHolder.getTenantId());
            dto.setTimestamp(System.currentTimeMillis());
            dto.setInstances(currentInstances());
            transport.heartbeat(dto);
        } catch (Throwable e) {
            log.warn("[cache-admin] heartbeat fail: {}", e.getMessage());
        }
    }

    private List<CacheInstanceInfoDTO> currentInstances() {
        return nodeAdminService.listInstances().getData();
    }

    @PreDestroy
    public void shutdown() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
