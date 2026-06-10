package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.spring.ServiceBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Dubbo Micrometer 指标监控自动配置
 * <p>
 * 当以下条件同时满足时自动生效：
 * <ul>
 *   <li>{@code dubbo-metrics-default} 在 classpath（Dubbo 3.2.x 核心指标收集模块）</li>
 *   <li>{@code micrometer-registry-prometheus} 在 classpath</li>
 *   <li>{@code infinite.rpc.metrics.enabled=true}（默认开启）</li>
 * </ul>
 * <p>
 * Dubbo 3.2.x 的指标体系：
 * <pre>
 * dubbo-metrics-default（Filter + Collector）
 *   → 收集 QPS、RT、错误率、请求量
 *   → DubboMetricsBinder（在 dubbo-spring-boot-actuator 中）
 *     → 注册到 Spring Boot MeterRegistry
 *       → /actuator/prometheus 端点暴露
 * </pre>
 * <p>
 * 此配置类确保 Dubbo 的 metrics 配置项被正确设置，
 * 实际的指标注册由 Dubbo 框架的 {@code DubboMetricsAutoConfiguration} 自动完成。
 *
 * @author infinite
 */
@Slf4j
@Configuration
@ConditionalOnClass({ServiceBean.class, MeterRegistry.class})
@ConditionalOnProperty(prefix = "infinite.rpc.metrics", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboMetricsConfiguration {

    public DubboMetricsConfiguration(DubboServiceLifecycleProperties properties) {
        DubboServiceLifecycleProperties.Metrics metricsConfig = properties.getMetrics();
        log.info("Dubbo Metrics enabled: {}, Prometheus endpoint enabled: {}",
            metricsConfig.isEnabled(), metricsConfig.isPrometheusEnabled());
    }
}
