package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import java.util.HashMap;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ApplicationConfig;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Dubbo ApplicationConfig 统一自动配置
 *
 * <p>创建唯一的 {@link ApplicationConfig} Bean，并收集所有 {@link DubboApplicationConfigCustomizer}
 * 依次应用，确保各模块的 Filter 激活参数合并到同一个 parameters Map 中。
 *
 * <p>此配置解决多个 AutoConfiguration 各自创建 ApplicationConfig 导致参数覆盖丢失的问题。
 * 各功能模块（AccessLog、Metrics、Lifecycle 等）通过注册 {@link DubboApplicationConfigCustomizer} Bean
 * 来贡献参数，而非直接创建 ApplicationConfig。
 *
 * <p>当用户自定义了 {@link ApplicationConfig} Bean 时（通过 {@code @ConditionalOnMissingBean}）， 本配置不创建默认
 * Bean，用户需自行设置 parameters。
 *
 * @author infinite
 * @see DubboApplicationConfigCustomizer
 */
@Slf4j
@AutoConfiguration
@ConditionalOnClass(ApplicationConfig.class)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboApplicationConfigAutoConfiguration {

    /**
     * 创建统一的 Dubbo ApplicationConfig Bean
     *
     * <p>初始化空的 parameters Map，然后依次应用所有 {@link DubboApplicationConfigCustomizer}。 Customizer 通过
     * {@code config.getParameters().put(key, value)} 追加参数。
     *
     * @param customizersProvider 所有注册的 Customizer（由 Spring 自动收集）
     * @return 合并了所有参数的 ApplicationConfig
     */
    @Bean
    @ConditionalOnMissingBean(ApplicationConfig.class)
    public ApplicationConfig dubboApplicationConfig(
            ObjectProvider<List<DubboApplicationConfigCustomizer>> customizersProvider) {
        ApplicationConfig config = new ApplicationConfig();
        config.setParameters(new HashMap<>());

        List<DubboApplicationConfigCustomizer> customizers = customizersProvider.getIfAvailable();
        if (customizers != null) {
            for (DubboApplicationConfigCustomizer customizer : customizers) {
                customizer.customize(config);
            }
        }

        log.info(
                "[DubboApplicationConfig] Unified ApplicationConfig created with parameters: {}",
                config.getParameters());
        return config;
    }

    /**
     * 注册 Metrics 禁用参数 Customizer
     *
     * <p>当 {@code infinite.rpc.metrics.enabled=false} 时， 通过 Customizer 向统一
     * ApplicationConfig.parameters 注入 {@code dubbo.metrics.enabled=false}， 禁用 Dubbo 内部 Metrics
     * 收集（Filter、Collector 不激活）。
     *
     * <p>当 {@code infinite.rpc.metrics.enabled=true}（默认）时， 不注册此 Customizer，Dubbo 按默认行为收集指标。
     *
     * <p>注意：此 Customizer 必须在本配置类中注册，而非 {@code DubboMetricsConfiguration}， 因为 {@code
     * DubboMetricsConfiguration} 的类级别条件为 {@code enabled=true}， 导致 {@code enabled=false}
     * 的方法级别条件永远无法满足。
     */
    @Bean
    @ConditionalOnProperty(prefix = "infinite.rpc.metrics", name = "enabled", havingValue = "false")
    public DubboApplicationConfigCustomizer metricsDisableCustomizer() {
        return config -> {
            config.getParameters().put("dubbo.metrics.enabled", "false");
            log.info("[Metrics] Dubbo internal metrics collection disabled via ApplicationConfig");
        };
    }
}
