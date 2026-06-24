package io.adana.infinite.framework.rpc.manager;

import io.adana.infinite.framework.rpc.endpoint.ServiceBeanInfo;
import io.adana.infinite.framework.rpc.endpoint.ServiceBeanInfo.ServiceStatus;
import io.adana.infinite.framework.rpc.event.ServiceOfflineEvent;
import io.adana.infinite.framework.rpc.event.ServiceOnlineEvent;
import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.spring.ServiceBean;
import org.apache.dubbo.metrics.collector.MetricsCollector;
import org.apache.dubbo.metrics.model.sample.CounterMetricSample;
import org.apache.dubbo.metrics.model.sample.GaugeMetricSample;
import org.apache.dubbo.metrics.model.sample.MetricSample;
import org.apache.dubbo.rpc.model.ApplicationModel;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Dubbo 服务生命周期管理器
 *
 * <p>负责管理 Dubbo ServiceBean 的上线、下线、状态查询等操作， 并从 Dubbo MetricsCollector 获取运行时指标（QPS/RT/错误率等）。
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

    /** Dubbo ApplicationModel，用于获取 MetricsCollector */
    private volatile ApplicationModel applicationModel;

    public DubboServiceLifecycleManager(
            ApplicationContext applicationContext, ApplicationEventPublisher eventPublisher) {
        this.applicationContext = applicationContext;
        this.eventPublisher = eventPublisher;
    }

    /** 初始化服务缓存 */
    @PostConstruct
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
     * @param serviceKey 服务唯一标识
     * @throws IllegalArgumentException 如果服务不存在
     */
    public void onlineService(String serviceKey) {
        ServiceBean<?> serviceBean = serviceBeanCache.get(serviceKey);
        if (serviceBean == null) {
            throw new IllegalArgumentException("Service not found: " + serviceKey);
        }

        if (serviceBean.isExported()) {
            log.info("Service already exported: {}", serviceKey);
            return;
        }

        try {
            serviceBean.export();
            serviceStatusCache.put(serviceKey, ServiceStatus.ONLINE);
            ServiceBeanInfo serviceInfo = buildServiceInfo(serviceKey, serviceBean);
            eventPublisher.publishEvent(new ServiceOnlineEvent(this, serviceInfo));
            log.info("Service online success: {}", serviceKey);
        } catch (Exception e) {
            log.error("Service online failed: {}", serviceKey, e);
            throw new RuntimeException("Failed to online service: " + serviceKey, e);
        }
    }

    /**
     * 下线指定服务
     *
     * @param serviceKey 服务唯一标识
     * @throws IllegalArgumentException 如果服务不存在
     */
    public void offlineService(String serviceKey) {
        ServiceBean<?> serviceBean = serviceBeanCache.get(serviceKey);
        if (serviceBean == null) {
            throw new IllegalArgumentException("Service not found: " + serviceKey);
        }

        if (!serviceBean.isExported()) {
            log.info("Service already unexported: {}", serviceKey);
            return;
        }

        try {
            serviceBean.unexport();
            serviceStatusCache.put(serviceKey, ServiceStatus.OFFLINE);
            ServiceBeanInfo serviceInfo = buildServiceInfo(serviceKey, serviceBean);
            eventPublisher.publishEvent(new ServiceOfflineEvent(this, serviceInfo));
            log.info("Service offline success: {}", serviceKey);
        } catch (Exception e) {
            log.error("Service offline failed: {}", serviceKey, e);
            throw new RuntimeException("Failed to offline service: " + serviceKey, e);
        }
    }

    /** 上线所有服务 */
    public void onlineAllServices() {
        for (String serviceKey : serviceBeanCache.keySet()) {
            try {
                onlineService(serviceKey);
            } catch (Exception e) {
                log.error("Failed to online service: {}", serviceKey, e);
            }
        }
    }

    /** 下线所有服务 */
    public void offlineAllServices() {
        for (String serviceKey : serviceBeanCache.keySet()) {
            try {
                offlineService(serviceKey);
            } catch (Exception e) {
                log.error("Failed to offline service: {}", serviceKey, e);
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
     * <p>Dubbo 3.3.x 的 dubbo-metrics-default 模块通过 SPI 自动注册 DefaultMetricsCollector，
     * 收集每个服务的请求数、QPS、RT、错误数等指标。
     *
     * <p>MetricsCollector.collect() 返回 List&lt;MetricSample&gt;，每个 MetricSample 包含：
     *
     * <ul>
     *   <li>name — 指标名称（如 dubbo.provider.requests.total）
     *   <li>tags — 标签 Map（含 interface=接口名, version, group 等）
     *   <li>子类 CounterMetricSample / GaugeMetricSample 提供 getValue() 取数值
     * </ul>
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
            // 通过 ApplicationModel 获取 MetricsCollector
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
                // 通过 tags 中的 interface 标签匹配当前服务
                Map<String, String> tags = sample.getTags();
                if (tags == null || !interfaceName.equals(tags.get("interface"))) {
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

                // 根据指标名称填充对应字段
                String lowerName = name.toLowerCase();
                if (lowerName.contains("total") || lowerName.contains("requests.total")) {
                    builder.totalRequests((long) value);
                } else if (lowerName.contains("succeed") || lowerName.contains("success")) {
                    builder.successiveRequests((long) value);
                } else if (lowerName.contains("failed") || lowerName.contains("error")) {
                    builder.failedRequests((long) value);
                } else if (lowerName.contains("qps")) {
                    builder.qps(value);
                } else if (lowerName.contains("rt")) {
                    builder.avgRt(value);
                }
            }
        } catch (Exception e) {
            // MetricsCollector 不可用时优雅降级，不影响主功能
            log.debug("Failed to enrich metrics for service: {}", interfaceName, e);
        }
    }
}
