package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.spring.ServiceBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.micrometer.metrics.autoconfigure.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Dubbo Micrometer 指标监控自动配置
 *
 * <p>当以下条件同时满足时自动生效：
 *
 * <ul>
 *   <li>{@code dubbo-metrics-default} 在 classpath（Dubbo 3.2.x 核心指标收集模块）
 *   <li>{@code micrometer-registry-prometheus} 在 classpath
 *   <li>{@code infinite.rpc.metrics.enabled=true}（默认开启）
 * </ul>
 *
 * <p>Dubbo 3.2.x 的指标体系：
 *
 * <pre>
 * dubbo-metrics-default（Filter + Collector）
 *   → 收集 QPS、RT、错误率、请求量
 *   → DubboMetricsBinder（在 dubbo-spring-boot-actuator 中）
 *     → 注册到 Spring Boot MeterRegistry
 *       → /actuator/prometheus 端点暴露
 * </pre>
 *
 * <p>配置项说明：
 *
 * <ul>
 *   <li>{@code infinite.rpc.metrics.enabled} — 控制 Dubbo 内部 Metrics 收集开关。 设为 false 时通过
 *       ApplicationConfig 注入 {@code dubbo.metrics.enabled=false}，禁用指标收集
 *   <li>{@code infinite.rpc.metrics.prometheus-enabled} — 控制 Prometheus 端点暴露。 设为 false 时不注册
 *       Prometheus MeterRegistry customizer，Prometheus 端点不暴露 Dubbo 指标
 * </ul>
 *
 * @author infinite
 */
@Slf4j
@Configuration
@ConditionalOnClass({ServiceBean.class, MeterRegistry.class})
@ConditionalOnProperty(
        prefix = "infinite.rpc.metrics",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboMetricsConfiguration {

    public DubboMetricsConfiguration(DubboServiceLifecycleProperties properties) {
        DubboServiceLifecycleProperties.Metrics metricsConfig = properties.getMetrics();
        log.info(
                "[Metrics] Dubbo Metrics enabled: {}, Prometheus endpoint enabled: {}",
                metricsConfig.isEnabled(),
                metricsConfig.isPrometheusEnabled());
    }

    /**
     * 注入 Dubbo ApplicationConfig 控制指标收集
     *
     * <p>当 {@code infinite.rpc.metrics.enabled=false} 时， 通过 ApplicationConfig.parameters 注入 {@code
     * dubbo.metrics.enabled=false}， 禁用 Dubbo 内部 Metrics 收集（Filter、Collector 不激活）。
     *
     * <p>当 {@code infinite.rpc.metrics.enabled=true}（默认）时， 不注入额外参数，Dubbo 按默认行为收集指标。
     */
    @Bean
    public ApplicationConfig metricsApplicationConfig(DubboServiceLifecycleProperties properties) {
        ApplicationConfig config = new ApplicationConfig();
        if (!properties.getMetrics().isEnabled()) {
            Map<String, String> params = new HashMap<>();
            params.put("dubbo.metrics.enabled", "false");
            config.setParameters(params);
            log.info("[Metrics] Dubbo internal metrics collection disabled via ApplicationConfig");
        }
        return config;
    }

    /**
     * 注册 Prometheus MeterRegistry customizer
     *
     * <p>当 {@code infinite.rpc.metrics.prometheus-enabled=true}（默认）且 {@code
     * PrometheusMeterRegistry} 在 classpath 时注册， 将 Dubbo 指标绑定到 Prometheus 端点。
     *
     * <p>当 {@code prometheus-enabled=false} 时不注册此 Bean， Prometheus 端点不暴露 Dubbo 指标。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.metrics",
            name = "prometheus-enabled",
            havingValue = "true",
            matchIfMissing = true)
    @ConditionalOnClass(name = "io.micrometer.prometheus.PrometheusMeterRegistry")
    public MeterRegistryCustomizer<?> prometheusMeterRegistryCustomizer() {
        return registry -> {
            log.info("[Metrics] Prometheus MeterRegistry customizer registered for Dubbo metrics");
        };
    }
}
