package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ConsumerConfig;
import org.apache.dubbo.config.ProviderConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Sentinel Dubbo3 集成自动配置
 *
 * <p>当以下条件满足时自动生效：
 *
 * <ul>
 *   <li>{@code sentinel-apache-dubbo3-adapter} 在 classpath
 * </ul>
 *
 * <p><b>重要</b>：Sentinel Dubbo3 Adapter 通过 Dubbo SPI 机制自动注册以下 ClusterFilter， <b>不需要本配置类做任何 Bean
 * 注册</b>：
 *
 * <ul>
 *   <li>{@code SentinelDubboConsumerFilter} — Consumer 侧限流、熔断
 *   <li>{@code SentinelDubboProviderFilter} — Provider 侧限流、熔断
 *   <li>{@code DubboAppContextFilter} — 应用上下文传播
 * </ul>
 *
 * 本配置类负责：
 *
 * <ol>
 *   <li>确认 sentinel-apache-dubbo3-adapter 依赖在 classpath 上
 *   <li>提供 {@code infinite.rpc.sentinel.enabled} 开关（默认开启）
 *   <li>当 enabled=false 时，通过 Dubbo ConsumerConfig/ProviderConfig 排除 Sentinel Filter
 * </ol>
 *
 * <p>使用方式：
 *
 * <pre>
 * // 在业务模块的 pom.xml 中添加依赖即可
 * &lt;dependency&gt;
 *   &lt;groupId&gt;com.alibaba.csp&lt;/groupId&gt;
 *   &lt;artifactId&gt;sentinel-apache-dubbo3-adapter&lt;/artifactId&gt;
 *   &lt;version&gt;1.8.8&lt;/version&gt;
 * &lt;/dependency&gt;
 *
 * // 规则通过 Sentinel Dashboard 或 Nacos 数据源配置
 * // 资源名格式：接口全限定名:方法名
 * // 示例：io.adana.infinite.system.api.user.UserRpcApi:getUserDetail
 * </pre>
 *
 * <p>关闭方式：
 *
 * <pre>
 * infinite:
 *   rpc:
 *     sentinel:
 *       enabled: false
 * </pre>
 *
 * @author stanley
 */
@Slf4j
@Configuration
@ConditionalOnClass(name = "com.alibaba.csp.sentinel.adapter.dubbo3.SentinelDubboConsumerFilter")
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboSentinelAutoConfiguration {

    public DubboSentinelAutoConfiguration(DubboServiceLifecycleProperties properties) {
        if (properties.getSentinel().isEnabled()) {
            log.info(
                    "[Sentinel-Dubbo3] Sentinel Dubbo3 adapter detected and enabled. "
                            + "Filters auto-registered via Dubbo SPI: SentinelDubboConsumerFilter, "
                            + "SentinelDubboProviderFilter, DubboAppContextFilter. "
                            + "Rules can be configured via Sentinel Dashboard or Nacos data-source.");
        } else {
            log.info(
                    "[Sentinel-Dubbo3] Sentinel Dubbo3 adapter detected but DISABLED by config "
                            + "(infinite.rpc.sentinel.enabled=false). Sentinel filters will be excluded.");
        }
    }

    /**
     * 当 Sentinel 开关关闭时，通过 Dubbo ConsumerConfig 排除 Sentinel Consumer ClusterFilter
     *
     * <p>Dubbo 支持在 filter 配置中使用 {@code -filterName} 前缀来排除指定 Filter。 Sentinel Dubbo3 Consumer
     * ClusterFilter 名称为 {@code sentinel.dubbo.consumer.filter}。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.sentinel",
            name = "enabled",
            havingValue = "false")
    public ConsumerConfig sentinelExcludeConsumerConfig() {
        ConsumerConfig config = new ConsumerConfig();
        config.setFilter("-sentinel.dubbo.consumer.filter");
        log.debug("[Sentinel-Dubbo3] Excluded Sentinel consumer filter via ConsumerConfig");
        return config;
    }

    /**
     * 当 Sentinel 开关关闭时，通过 Dubbo ProviderConfig 排除 Sentinel Provider ClusterFilter
     *
     * <p>Sentinel Dubbo3 Provider ClusterFilter 名称为 {@code sentinel.dubbo.provider.filter}。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.sentinel",
            name = "enabled",
            havingValue = "false")
    public ProviderConfig sentinelExcludeProviderConfig() {
        ProviderConfig config = new ProviderConfig();
        config.setFilter("-sentinel.dubbo.provider.filter");
        log.debug("[Sentinel-Dubbo3] Excluded Sentinel provider filter via ProviderConfig");
        return config;
    }
}
