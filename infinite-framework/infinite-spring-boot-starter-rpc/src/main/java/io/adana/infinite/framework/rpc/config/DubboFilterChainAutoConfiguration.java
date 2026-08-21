package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter;
import io.adana.infinite.framework.rpc.filter.InFlightRequestFilter;
import io.adana.infinite.framework.rpc.manager.DubboGracefulShutdownManager;
import io.adana.infinite.framework.rpc.manager.DubboServiceLifecycleManager;
import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ApplicationConfig;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

/**
 * 框架内置 Dubbo Filter 链统一装配
 *
 * <p>合并装配三个同模式的 Filter 配套能力（注册 {@link DubboApplicationConfigCustomizer} 激活参数 + 向 Dubbo SPI Filter
 * 注入静态引用 + 容器关闭时清理）：
 *
 * <ul>
 *   <li>上下文传播 - {@code infinite.rpc.context-propagation.enabled}（默认 true）
 *   <li>RPC 访问日志 - {@code infinite.rpc.access-log.enabled}（默认 true）
 *   <li>优雅停机 - {@code infinite.rpc.graceful-shutdown.enabled}（默认 true）
 * </ul>
 *
 * <p><b>开关独立性约束</b>：本类不携带任何类级条件装配（仅保留 {@code @ConditionalOnClass}）， 每组 Bean 各自带方法级
 * {@code @ConditionalOnProperty}--关闭任一开关不得影响其余两组。 类级条件曾导致非 Web 应用中上下文传播/优雅停机静默失效（已修复的缺陷），合并时不得回潮。
 *
 * <p><b>非 Web 兼容</b>：三组装配均不依赖 Web 环境与 {@code infinite.rpc.lifecycle.*} 配置， 纯 Dubbo Provider（非 Web
 * 应用）同样生效。
 *
 * @author stanley
 */
@Slf4j
@AutoConfiguration
@ConditionalOnClass(ApplicationConfig.class)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboFilterChainAutoConfiguration {

    // ==================== 上下文传播（infinite.rpc.context-propagation.enabled）====================

    /**
     * 注册上下文传播激活参数 Customizer
     *
     * <p>{@code ContextPropagationConsumerFilter} 使用 {@code @Activate(value=...)} 条件激活， 需要 URL
     * 中包含对应参数。本 Customizer 向统一 ApplicationConfig.parameters 中注入激活参数。
     *
     * <p>同时在 Bean 创建时向 Consumer Filter 注入 ApplicationContext（Filter 通过 Dubbo SPI 加载，非 Spring
     * Bean，只能静态注入），供其发现 {@code ContextHolder} Bean。注入放在本方法内而非类构造器， 确保仅在开关开启时执行。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.context-propagation",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public DubboApplicationConfigCustomizer contextPropagationCustomizer(
            ApplicationContext applicationContext) {
        ContextPropagationConsumerFilter.setApplicationContext(applicationContext);
        log.info(
                "[ContextPropagation] Enabled (independent of web environment and lifecycle config)");
        return config -> config.getParameters().put("infinite.context.propagation.enabled", "true");
    }

    /**
     * 注册上下文传播 Filter 静态引用清理回调
     *
     * <p>在 Spring 容器关闭时清理 Filter 的静态引用，防止内存泄漏。 Filter 通过 Dubbo SPI 加载，非 Spring
     * Bean，其静态引用不会随容器关闭自动释放。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.context-propagation",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public ContextPropagationFilterCleanupCallback contextPropagationFilterCleanupCallback() {
        return new ContextPropagationFilterCleanupCallback();
    }

    /** ContextPropagationConsumerFilter 静态引用清理回调 */
    static class ContextPropagationFilterCleanupCallback implements DisposableBean {
        @Override
        public void destroy() {
            ContextPropagationConsumerFilter.cleanup();
            log.info("[ContextPropagation] Filter static references cleaned up");
        }
    }

    // ==================== 访问日志（infinite.rpc.access-log.enabled）====================

    /**
     * 注册访问日志激活参数 Customizer
     *
     * <p>{@code RpcAccessLogFilter} 的 {@code @Activate(value="infinite.access.log.enabled")} 仅在 URL
     * 中包含此参数时才激活。本 Customizer 向统一 ApplicationConfig.parameters 中注入该参数， 使 Filter 在 enabled=true
     * 时自动激活。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.access-log",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public DubboApplicationConfigCustomizer accessLogCustomizer() {
        return config -> {
            config.getParameters().put("infinite.access.log.enabled", "true");
            log.info("[RpcAccessLog] Access log filter activation parameter registered");
        };
    }

    // ==================== 优雅停机（infinite.rpc.graceful-shutdown.enabled）====================

    /**
     * 注册优雅停机激活参数 Customizer
     *
     * <p>{@code InFlightRequestFilter} 使用 {@code @Activate(value=...)} 条件激活， 需要 URL 中包含对应参数。本
     * Customizer 向统一 ApplicationConfig.parameters 中注入激活参数。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.graceful-shutdown",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public DubboApplicationConfigCustomizer gracefulShutdownCustomizer() {
        return config -> config.getParameters().put("infinite.graceful.shutdown.enabled", "true");
    }

    /**
     * 优雅停机管理器
     *
     * <p>通过 {@link ObjectProvider} 弱依赖 {@link DubboServiceLifecycleManager}： 存在时停机前先下线全部 Dubbo
     * 服务（拒绝新请求）； 缺失时（非 Web 应用或 lifecycle 关闭）降级为仅等待在途请求完成。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.graceful-shutdown",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public DubboGracefulShutdownManager dubboGracefulShutdownManager(
            ObjectProvider<DubboServiceLifecycleManager> lifecycleManagerProvider,
            DubboServiceLifecycleProperties properties) {
        long timeoutMs = properties.getGracefulShutdown().getTimeoutMs();
        DubboServiceLifecycleManager lifecycleManager = lifecycleManagerProvider.getIfAvailable();
        if (lifecycleManager == null) {
            log.info(
                    "[GracefulShutdown] DubboServiceLifecycleManager not available "
                            + "(non-web application or lifecycle disabled); "
                            + "degrading to in-flight request draining only");
        }
        DubboGracefulShutdownManager shutdownManager =
                new DubboGracefulShutdownManager(lifecycleManager, timeoutMs);
        // 注入到 InFlightRequestFilter（Filter 通过 SPI 加载，无法直接 Spring 注入）
        InFlightRequestFilter.setShutdownManager(shutdownManager);
        log.info("[GracefulShutdown] Enabled with timeout={}ms", timeoutMs);
        return shutdownManager;
    }

    /**
     * 注册优雅停机 Filter 静态引用清理回调
     *
     * <p>在 Spring 容器关闭时清理 Filter 的静态引用，防止内存泄漏。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.graceful-shutdown",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public GracefulShutdownFilterCleanupCallback gracefulShutdownFilterCleanupCallback() {
        return new GracefulShutdownFilterCleanupCallback();
    }

    /** InFlightRequestFilter 静态引用清理回调 */
    static class GracefulShutdownFilterCleanupCallback implements DisposableBean {
        @Override
        public void destroy() {
            InFlightRequestFilter.cleanup();
            log.info("[GracefulShutdown] Filter static references cleaned up");
        }
    }
}
