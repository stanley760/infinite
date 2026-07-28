package io.adana.infinite.framework.rpc.config;

import org.apache.dubbo.config.ApplicationConfig;

/**
 * Dubbo {@link ApplicationConfig} 自定义器
 *
 * <p>用于向统一的 {@link ApplicationConfig} Bean 追加 parameters， 避免多个 AutoConfiguration 各自创建独立的
 * ApplicationConfig 导致参数覆盖丢失。
 *
 * <p>使用方式（在各 AutoConfiguration 中注册 Bean）：
 *
 * <pre>
 * &#64;Bean
 * public DubboApplicationConfigCustomizer myCustomizer() {
 *     return config -&gt; {
 *         config.getParameters().put("my.filter.enabled", "true");
 *     };
 * }
 * </pre>
 *
 * <p>此模式遵循 Spring Boot 惯例（类似 {@code MeterRegistryCustomizer}、{@code RestTemplateCustomizer}）。
 *
 * @author infinite
 * @see DubboApplicationConfigAutoConfiguration
 */
@FunctionalInterface
public interface DubboApplicationConfigCustomizer {

    /**
     * 自定义 ApplicationConfig
     *
     * <p>实现应通过 {@code config.getParameters().put(key, value)} 追加参数， 而非调用 {@code
     * config.setParameters(...)}（后者会覆盖已有参数）。
     *
     * @param config Dubbo ApplicationConfig 实例（parameters Map 已初始化）
     */
    void customize(ApplicationConfig config);
}
