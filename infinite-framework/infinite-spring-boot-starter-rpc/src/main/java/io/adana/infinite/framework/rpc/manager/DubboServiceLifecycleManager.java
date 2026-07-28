package io.adana.infinite.framework.rpc.manager;

import io.adana.infinite.framework.rpc.endpoint.ServiceBeanInfo;
import io.adana.infinite.framework.rpc.endpoint.ServiceBeanInfo.ServiceStatus;
import io.adana.infinite.framework.rpc.event.ServiceOfflineEvent;
import io.adana.infinite.framework.rpc.event.ServiceOnlineEvent;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.spring.ServiceBean;
import org.apache.dubbo.metrics.collector.MetricsCollector;
import org.apache.dubbo.metrics.model.sample.CounterMetricSample;
import org.apache.dubbo.metrics.model.sample.GaugeMetricSample;
import org.apache.dubbo.metrics.model.sample.MetricSample;
import org.apache.dubbo.rpc.Exporter;
import org.apache.dubbo.rpc.model.ApplicationModel;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;

/**
 * Dubbo 服务生命周期管理器
 *
 * <p>负责管理 Dubbo ServiceBean 的上线、下线、状态查询等操作， 并从 Dubbo MetricsCollector 获取运行时指标（QPS/RT/错误率等）。
 *
 * <p>上下线采用 {@link Exporter#unregister()} / {@link Exporter#register()} 方式， 仅从注册中心注销/注册服务 URL，
 * 而不销毁底层 Exporter。这避免了 {@code ServiceBean.unexport()} 不可逆的问题， 使服务可以反复上下线。
 *
 * @author infinite
 */
@Slf4j
public class DubboServiceLifecycleManager {

    private final ApplicationContext applicationContext;
    private final ApplicationEventPublisher eventPublisher;

    /** 服务状态缓存 key: serviceKey (interface:version:group) value: 服务状态 */
    private final Map<String, ServiceStatus> serviceStatusCache = new ConcurrentHashMap<>();

    /** 服务 Bean 缓存 */
    private final Map<String, ServiceBean<?>> serviceBeanCache = new ConcurrentHashMap<>();

    /** 服务 Exporter 缓存 key: serviceKey, value: Exporter 列表 */
    private final Map<String, List<Exporter<?>>> serviceExporterCache = new ConcurrentHashMap<>();

    /** Dubbo ApplicationModel，用于获取 MetricsCollector */
    private volatile ApplicationModel applicationModel;

    public DubboServiceLifecycleManager(
            ApplicationContext applicationContext, ApplicationEventPublisher eventPublisher) {
        this.applicationContext = applicationContext;
        this.eventPublisher = eventPublisher;
    }

    /** 初始化服务缓存，在 Spring 容器刷新完成后执行 */
    @EventListener(ContextRefreshedEvent.class)
    @SuppressWarnings("rawtypes")
    public void initServiceCache() {
        Map<String, ServiceBean> serviceBeans =
                applicationContext.getBeansOfType(ServiceBean.class);
        for (Map.Entry<String, ServiceBean> entry : serviceBeans.entrySet()) {
            ServiceBean<?> serviceBean = entry.getValue();
            String serviceKey = buildServiceKey(serviceBean);
            serviceBeanCache.put(serviceKey, serviceBean);
            // 初始化状态，如果已导出则为在线，否则为离线
            ServiceStatus status =
                    serviceBean.isExported() ? ServiceStatus.ONLINE : ServiceStatus.OFFLINE;
            serviceStatusCache.put(serviceKey, status);

            // 缓存 Exporter 引用（用于后续上下线操作）
            cacheExporters(serviceKey, serviceBean);

            // 尝试获取 ApplicationModel
            if (applicationModel == null) {
                try {
                    applicationModel = serviceBean.getApplicationModel();
                } catch (Exception e) {
                    log.debug("Failed to get ApplicationModel from ServiceBean", e);
                }
            }
        }
        log.info(
                "DubboServiceLifecycleManager initialized with {} services",
                serviceBeanCache.size());
    }

    /**
     * 缓存服务的 Exporter 引用
     *
     * <p>Exporter 是通过 {@link ServiceBean#export()} 创建的，持有服务的注册信息。 通过 {@link
     * Exporter#unregister()}/{@link Exporter#register()} 可以从注册中心注销/注册， 实现可逆的上下线操作。
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void cacheExporters(String serviceKey, ServiceBean<?> serviceBean) {
        if (!serviceBean.isExported()) {
            return;
        }
        try {
            // ServiceBean 继承 ServiceConfig，exporters 字段存储了所有 Exporter
            // 通过反射获取，因为 ServiceConfig 没有公开 getter
            java.lang.reflect.Field exportersField =
                    serviceBean.getClass().getSuperclass().getDeclaredField("exporters");
            exportersField.setAccessible(true);
            Map<?, List<Exporter>> exportersMap =
                    (Map<?, List<Exporter>>) exportersField.get(serviceBean);
            if (exportersMap != null) {
                List<Exporter<?>> allExporters = new ArrayList<>();
                for (List<Exporter> list : exportersMap.values()) {
                    for (Exporter exporter : list) {
                        allExporters.add(exporter);
                    }
                }
                if (!allExporters.isEmpty()) {
                    serviceExporterCache.put(serviceKey, allExporters);
                }
            }
        } catch (NoSuchFieldException e) {
            // Dubbo 版本变更可能导致字段名变化，降级处理
            log.debug(
                    "[Lifecycle] Failed to cache exporters for service {} (field structure changed), "
                            + "falling back to unexport/export mode",
                    serviceKey);
        } catch (IllegalAccessException e) {
            log.debug("[Lifecycle] Failed to access exporters field for service {}", serviceKey, e);
        } catch (Exception e) {
            log.debug(
                    "[Lifecycle] Unexpected error caching exporters for service {}", serviceKey, e);
        }
    }

    /**
     * 获取所有 Dubbo 服务
     *
     * @return 服务信息列表
     */
    public Map<String, ServiceBeanInfo> getAllServices() {
        Map<String, ServiceBeanInfo> result = new LinkedHashMap<>();
        for (Map.Entry<String, ServiceBean<?>> entry : serviceBeanCache.entrySet()) {
            String serviceKey = entry.getKey();
            ServiceBean<?> serviceBean = entry.getValue();
            result.put(serviceKey, buildServiceInfo(serviceKey, serviceBean));
        }
        return result;
    }

    /**
     * 获取服务状态
     *
     * @param serviceKey 服务唯一标识
     * @return 服务状态
     */
    public ServiceStatus getServiceStatus(String serviceKey) {
        return serviceStatusCache.getOrDefault(serviceKey, ServiceStatus.OFFLINE);
    }

    /**
     * 上线指定服务
     *
     * <p>优先使用 {@link Exporter#register()} 从注册中心重新注册，避免 {@code ServiceBean.export()} 的不可逆问题。 如果
     * Exporter 缓存不可用，降级为 {@code ServiceBean.export()}。
     *
     * @param serviceKey 服务唯一标识
     * @throws IllegalArgumentException 如果服务不存在
     */
    public void onlineService(String serviceKey) {
        ServiceBean<?> serviceBean = serviceBeanCache.get(serviceKey);
        if (serviceBean == null) {
            throw new IllegalArgumentException("Service not found: " + serviceKey);
        }

        // 优先使用 Exporter.register()（可逆操作）
        List<Exporter<?>> exporters = serviceExporterCache.get(serviceKey);
        if (exporters != null && !exporters.isEmpty()) {
            for (Exporter<?> exporter : exporters) {
                try {
                    exporter.register();
                } catch (Exception e) {
                    log.warn(
                            "[Lifecycle] Failed to register exporter for service {}",
                            serviceKey,
                            e);
                }
            }
            serviceStatusCache.put(serviceKey, ServiceStatus.ONLINE);
            ServiceBeanInfo serviceInfo = buildServiceInfo(serviceKey, serviceBean);
            eventPublisher.publishEvent(new ServiceOnlineEvent(this, serviceInfo));
            log.info("[Lifecycle] Service online (via registry register): {}", serviceKey);
            return;
        }

        // 降级：使用 ServiceBean.export()
        if (serviceBean.isExported()) {
            log.info("Service already exported: {}", serviceKey);
            return;
        }

        try {
            serviceBean.export();
            serviceStatusCache.put(serviceKey, ServiceStatus.ONLINE);
            // 缓存新创建的 Exporter
            cacheExporters(serviceKey, serviceBean);
            ServiceBeanInfo serviceInfo = buildServiceInfo(serviceKey, serviceBean);
            eventPublisher.publishEvent(new ServiceOnlineEvent(this, serviceInfo));
            log.info("[Lifecycle] Service online (via export): {}", serviceKey);
        } catch (Exception e) {
            log.error("[Lifecycle] Service online failed: {}", serviceKey, e);
            throw new RuntimeException("Failed to online service: " + serviceKey, e);
        }
    }

    /**
     * 下线指定服务
     *
     * <p>优先使用 {@link Exporter#unregister()} 从注册中心注销，避免 {@code ServiceBean.unexport()} 的不可逆问题。 如果
     * Exporter 缓存不可用，降级为 {@code ServiceBean.unexport()}（注意：此操作不可逆）。
     *
     * @param serviceKey 服务唯一标识
     * @throws IllegalArgumentException 如果服务不存在
     */
    public void offlineService(String serviceKey) {
        ServiceBean<?> serviceBean = serviceBeanCache.get(serviceKey);
        if (serviceBean == null) {
            throw new IllegalArgumentException("Service not found: " + serviceKey);
        }

        // 优先使用 Exporter.unregister()（可逆操作）
        List<Exporter<?>> exporters = serviceExporterCache.get(serviceKey);
        if (exporters != null && !exporters.isEmpty()) {
            for (Exporter<?> exporter : exporters) {
                try {
                    exporter.unregister();
                } catch (Exception e) {
                    log.warn(
                            "[Lifecycle] Failed to unregister exporter for service {}",
                            serviceKey,
                            e);
                }
            }
            serviceStatusCache.put(serviceKey, ServiceStatus.OFFLINE);
            ServiceBeanInfo serviceInfo = buildServiceInfo(serviceKey, serviceBean);
            eventPublisher.publishEvent(new ServiceOfflineEvent(this, serviceInfo));
            log.info("[Lifecycle] Service offline (via registry unregister): {}", serviceKey);
            return;
        }

        // 降级：使用 ServiceBean.unexport()（不可逆，但保证功能可用）
        if (!serviceBean.isExported()) {
            log.info("Service already unexported: {}", serviceKey);
            return;
        }

        log.warn(
                "[Lifecycle] No cached exporters for service {}, falling back to unexport() "
                        + "(this operation is NOT reversible)",
                serviceKey);
        try {
            serviceBean.unexport();
            serviceStatusCache.put(serviceKey, ServiceStatus.OFFLINE);
            ServiceBeanInfo serviceInfo = buildServiceInfo(serviceKey, serviceBean);
            eventPublisher.publishEvent(new ServiceOfflineEvent(this, serviceInfo));
            log.info("[Lifecycle] Service offline (via unexport): {}", serviceKey);
        } catch (Exception e) {
            log.error("[Lifecycle] Service offline failed: {}", serviceKey, e);
            throw new RuntimeException("Failed to offline service: " + serviceKey, e);
        }
    }

    /** 上线所有服务 */
    public void onlineAllServices() {
        for (String serviceKey : serviceBeanCache.keySet()) {
            try {
                onlineService(serviceKey);
            } catch (Exception e) {
                log.error("[Lifecycle] Failed to online service: {}", serviceKey, e);
            }
        }
    }

    /** 下线所有服务 */
    public void offlineAllServices() {
        for (String serviceKey : serviceBeanCache.keySet()) {
            try {
                offlineService(serviceKey);
            } catch (Exception e) {
                log.error("[Lifecycle] Failed to offline service: {}", serviceKey, e);
            }
        }
    }

    /** 构建服务唯一标识 */
    private String buildServiceKey(ServiceBean<?> serviceBean) {
        String interfaceName = serviceBean.getInterface();
        String version = serviceBean.getVersion() != null ? serviceBean.getVersion() : "0.0.0";
        String group = serviceBean.getGroup() != null ? serviceBean.getGroup() : "default";
        return interfaceName + ":" + version + ":" + group;
    }

    /** 构建服务信息（含运行时指标） */
    private ServiceBeanInfo buildServiceInfo(String serviceKey, ServiceBean<?> serviceBean) {
        Map<String, String> parameters = new HashMap<>();
        if (serviceBean.getParameters() != null) {
            parameters.putAll(serviceBean.getParameters());
        }

        ServiceBeanInfo.ServiceBeanInfoBuilder builder =
                ServiceBeanInfo.builder()
                        .serviceKey(serviceKey)
                        .interfaceName(serviceBean.getInterface())
                        .version(serviceBean.getVersion())
                        .group(serviceBean.getGroup())
                        .status(getServiceStatus(serviceKey))
                        .exported(serviceBean.isExported())
                        .protocol(
                                serviceBean.getProtocol() != null
                                        ? serviceBean.getProtocol().getName()
                                        : null)
                        .port(
                                serviceBean.getProtocol() != null
                                        ? serviceBean.getProtocol().getPort()
                                        : null)
                        .parameters(parameters);

        // 尝试从 Dubbo MetricsCollector 获取运行时指标
        enrichMetrics(builder, serviceBean.getInterface());

        return builder.build();
    }

    /**
     * 从 Dubbo MetricsCollector 获取运行时指标并填充到 ServiceBeanInfo
     *
     * <p>使用精确的指标名称匹配，并按 {@code side=provider} tag 过滤，避免 Provider/Consumer 指标混淆。
     *
     * <p>如果 dubbo-metrics-default 未引入或 MetricsCollector 不可用，指标字段保持 null（优雅降级）。
     *
     * @param builder ServiceBeanInfo 构建器
     * @param interfaceName 服务接口全限定名
     */
    private void enrichMetrics(
            ServiceBeanInfo.ServiceBeanInfoBuilder builder, String interfaceName) {
        if (applicationModel == null) {
            return;
        }

        try {
            MetricsCollector<?> collector =
                    applicationModel.getBeanFactory().getBean(MetricsCollector.class);
            if (collector == null) {
                return;
            }

            List<MetricSample> metrics = collector.collect();
            if (metrics == null || metrics.isEmpty()) {
                return;
            }

            for (MetricSample sample : metrics) {
                Map<String, String> tags = sample.getTags();
                if (tags == null) {
                    continue;
                }

                // 按 interface 和 side=provider 过滤，避免 Consumer 指标混入
                if (!interfaceName.equals(tags.get("interface"))) {
                    continue;
                }
                if (!"provider".equals(tags.get("side"))) {
                    continue;
                }

                String name = sample.getName();
                if (name == null) {
                    continue;
                }

                // 根据指标子类提取数值
                double value;
                if (sample instanceof CounterMetricSample<?> counter) {
                    Number num = counter.getValue();
                    if (num == null) {
                        continue;
                    }
                    value = num.doubleValue();
                } else if (sample instanceof GaugeMetricSample<?> gauge) {
                    value = gauge.applyAsDouble();
                } else {
                    continue;
                }

                // 使用精确指标名称匹配
                if ("dubbo.provider.requests.total".equals(name)
                        || "dubbo.provider.requests".equals(name)) {
                    builder.totalRequests((long) value);
                } else if ("dubbo.provider.requests.succeed".equals(name)
                        || "dubbo.provider.requests.success".equals(name)) {
                    builder.successiveRequests((long) value);
                } else if ("dubbo.provider.requests.failed".equals(name)
                        || "dubbo.provider.requests.fail".equals(name)) {
                    builder.failedRequests((long) value);
                } else if (name.contains("qps")) {
                    builder.qps(value);
                } else if (name.contains("rt") || name.contains("elapsed")) {
                    builder.avgRt(value);
                }
            }
        } catch (Exception e) {
            // MetricsCollector 不可用时优雅降级，不影响主功能
            log.debug("Failed to enrich metrics for service: {}", interfaceName, e);
        }
    }
}
