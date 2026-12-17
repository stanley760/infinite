package io.adana.infinite.framework.cache.admin.report;

import io.adana.infinite.framework.cache.admin.config.CacheConfigOverrideApplier;
import io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder;
import io.adana.infinite.framework.cache.admin.service.CacheNodeAdminService;
import io.adana.infinite.framework.cache.admin.support.CacheInstanceIdentity;
import io.adana.infinite.framework.cache.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.config.ConfigMap;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceInfoDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheNamespacePolicyDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheNamespaceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO;
import io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

/**
 * 实例注册器：启动全量注册 + 定时心跳（携带最新实例清单，覆盖运行期新建的缓存）。
 *
 * <p>同时承担 P2 覆盖与 P3 策略的启动/心跳全量自愈同步，以及 P3 命名空间注册上报。
 *
 * @author stanley
 */
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class CacheInstanceRegistrar {

    private final CacheNodeAdminService nodeAdminService;
    private final CacheAdminTransport transport;
    private final CacheInstanceIdentity identity;
    private final CacheConfigOverrideApplier overrideApplier;
    private final CacheGovernancePolicyHolder governanceHolder;
    private final CacheManager cacheManager;
    private final ConfigMap configMap;
    private final int heartbeatSeconds;

    private ScheduledExecutorService scheduler;

    public CacheInstanceRegistrar(
            CacheNodeAdminService nodeAdminService,
            CacheAdminTransport transport,
            CacheInstanceIdentity identity,
            CacheConfigOverrideApplier overrideApplier,
            CacheGovernancePolicyHolder governanceHolder,
            CacheManager cacheManager,
            ConfigMap configMap,
            int heartbeatSeconds) {
        this.nodeAdminService = nodeAdminService;
        this.transport = transport;
        this.identity = identity;
        this.overrideApplier = overrideApplier;
        this.governanceHolder = governanceHolder;
        this.cacheManager = cacheManager;
        this.configMap = configMap;
        this.heartbeatSeconds = Math.max(30, heartbeatSeconds);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        register();
        syncOverrides();
        registerNamespaces();
        syncPolicies();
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
        syncOverrides();
        registerNamespaces();
        syncPolicies();
    }

    /** 命名空间注册上报：新命名空间待审批，已存在保留审批状态（P3） */
    private void registerNamespaces() {
        if (governanceHolder == null) {
            return;
        }
        try {
            Set<String> seen = new LinkedHashSet<>();
            List<CacheNamespacePolicyDTO> list = new ArrayList<>();
            if (configMap != null) {
                for (Object obj : configMap.getMethodInfoSnapshot().values()) {
                    CacheInvokeConfig ic = (CacheInvokeConfig) obj;
                    CacheExtendAnnotationConfig ext = ic.getCacheExtendAnnotationConfig();
                    if (ext != null
                            && ext.getGroup() != null
                            && ext.getName() != null
                            && !CacheConstant.isUndefined(ext.getName())
                            && seen.add(ext.getGroup() + "/" + ext.getName())) {
                        list.add(namespace(ext.getGroup(), ext.getName()));
                    }
                }
            }
            Map<String, Map<String, io.adana.infinite.framework.cache.core.support.Cache>> all =
                    cacheManager.getAllCaches();
            all.forEach(
                    (group, map) ->
                            map.keySet()
                                    .forEach(
                                            name -> {
                                                if (seen.add(group + "/" + name)) {
                                                    list.add(namespace(group, name));
                                                }
                                            }));
            CacheNamespaceRegisterDTO dto = new CacheNamespaceRegisterDTO();
            dto.setAppName(identity.getAppName());
            dto.setNamespaces(list);
            transport.registerNamespaces(dto);
        } catch (Throwable e) {
            log.warn("[cache-admin] register namespaces fail: {}", e.getMessage());
        }
    }

    private CacheNamespacePolicyDTO namespace(String group, String name) {
        CacheNamespacePolicyDTO p = new CacheNamespacePolicyDTO();
        p.setGroup(group);
        p.setCacheName(name);
        return p;
    }

    /** 启动 + 每次心跳全量拉取治理策略：广播丢失/节点重启后的自愈通道（P3） */
    private void syncPolicies() {
        if (governanceHolder == null) {
            return;
        }
        try {
            CachePolicyListDTO dto = transport.fetchPolicies(identity.getAppName());
            if (dto != null) {
                governanceHolder.applyFullState(dto);
            }
        } catch (Throwable e) {
            log.warn("[cache-admin] sync policies fail: {}", e.getMessage());
        }
    }

    /** 启动 + 每次心跳全量拉取覆盖清单：广播丢失/节点重启后的自愈通道（P2） */
    private void syncOverrides() {
        try {
            CacheOverrideListDTO list = transport.fetchOverrides(identity.getAppName());
            if (list != null) {
                overrideApplier.applyFullState(list.getOverrides());
            }
        } catch (Throwable e) {
            log.warn("[cache-admin] sync overrides fail: {}", e.getMessage());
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
