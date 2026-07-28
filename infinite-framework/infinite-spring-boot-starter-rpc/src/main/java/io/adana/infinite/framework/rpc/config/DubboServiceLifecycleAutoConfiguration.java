package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.endpoint.DubboServiceLifecycleEndpoint;
import io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter;
import io.adana.infinite.framework.rpc.filter.InFlightRequestFilter;
import io.adana.infinite.framework.rpc.manager.DubboGracefulShutdownManager;
import io.adana.infinite.framework.rpc.manager.DubboServiceLifecycleManager;
import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.spring.ServiceBean;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ContextRefreshedEvent;

/**
 * Dubbo 服务生命周期管理与增强自动配置
 *
 * <p>装配内容：
 *
 * <ul>
 *   <li>DubboServiceLifecycleManager — 服务上线/下线管理
 *   <li>DubboGracefulShutdownManager — 优雅停机（@PreDestroy 下线 + 等待在途）
 *   <li>InFlightRequestFilter — 在途请求计数（注入 ShutdownManager）
 * </ul>
 *
 * @author infinite
 */
@Slf4j
@Configuration
@ConditionalOnWebApplication
@ConditionalOnClass(ServiceBean.class)
@ConditionalOnProperty(
        prefix = "infinite.rpc.lifecycle",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboServiceLifecycleAutoConfiguration {

    private final ApplicationContext applicationContext;
    private final ApplicationEventPublisher eventPublisher;
    private final DubboServiceLifecycleProperties properties;

    public DubboServiceLifecycleAutoConfiguration(
            DubboServiceLifecycleProperties properties,
            ApplicationContext applicationContext,
            ApplicationEventPublisher eventPublisher) {
        this.properties = properties;
        this.applicationContext = applicationContext;
        this.eventPublisher = eventPublisher;
        // 注入 ApplicationContext 到 Consumer Filter（Filter 通过 Dubbo SPI 加载，非 Spring Bean）
        ContextPropagationConsumerFilter.setApplicationContext(applicationContext);
        log.info(
                "Dubbo Service Lifecycle Management enabled: {}",
                properties.getLifecycle().isEnabled());
    }

    /**
     * 注册上下文传播激活参数 Customizer
     *
     * <p>{@code ContextPropagationConsumerFilter} 使用 {@code @Activate(value=...)} 条件激活， 需要 URL
     * 中包含对应参数。本 Customizer 向统一 ApplicationConfig.parameters 中注入激活参数。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.lifecycle",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public DubboApplicationConfigCustomizer contextPropagationCustomizer() {
        return config -> {
            config.getParameters().put("infinite.context.propagation.enabled", "true");
        };
    }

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
        return config -> {
            config.getParameters().put("infinite.graceful.shutdown.enabled", "true");
        };
    }

    @Bean
    public DubboServiceLifecycleManager dubboServiceLifecycleManager() {
        return new DubboServiceLifecycleManager(applicationContext, eventPublisher);
    }

    /**
     * 启动时自动上线所有 Dubbo 服务
     *
     * <p>当 {@code infinite.rpc.lifecycle.auto-online=true}（默认）时， 在 Spring 容器刷新完成后自动调用 {@link
     * DubboServiceLifecycleManager#onlineAllServices()}。 设置 {@code auto-online=false}
     * 可禁止自动上线，服务需手动上线。
     */
    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.lifecycle",
            name = "auto-online",
            havingValue = "true",
            matchIfMissing = true)
    public ApplicationListener<ContextRefreshedEvent> autoOnlineListener(
            DubboServiceLifecycleManager lifecycleManager) {
        return event -> {
            log.info("[Lifecycle] Auto-online all Dubbo services...");
            lifecycleManager.onlineAllServices();
        };
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.rpc.graceful-shutdown",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public DubboGracefulShutdownManager dubboGracefulShutdownManager(
            DubboServiceLifecycleManager lifecycleManager) {
        long timeoutMs = properties.getGracefulShutdown().getTimeoutMs();
        DubboGracefulShutdownManager shutdownManager =
                new DubboGracefulShutdownManager(lifecycleManager, timeoutMs);
        // 注入到 InFlightRequestFilter（Filter 通过 SPI 加载，无法直接 Spring 注入）
        InFlightRequestFilter.setShutdownManager(shutdownManager);
        log.info("[GracefulShutdown] Enabled with timeout={}ms", timeoutMs);
        return shutdownManager;
    }

    /**
     * 注册 Filter 静态引用清理回调
     *
     * <p>在 Spring 容器关闭时清理 Filter 的静态引用，防止内存泄漏。 Filter 通过 Dubbo SPI 加载，非 Spring
     * Bean，其静态引用不会随容器关闭自动释放。
     */
    @Bean
    public FilterCleanupCallback filterCleanupCallback() {
        return new FilterCleanupCallback();
    }

    /** Filter 静态引用清理回调 */
    static class FilterCleanupCallback implements DisposableBean {
        @Override
        public void destroy() {
            ContextPropagationConsumerFilter.cleanup();
            InFlightRequestFilter.cleanup();
            log.info("[Lifecycle] Filter static references cleaned up");
        }
    }

    /**
     * 注册 Dubbo 服务生命周期 Actuator 端点
     *
     * <p>提供 {@code /actuator/dubbo/services} 端点，支持服务上线、下线、状态查询等操作。 仅在 Web 环境且 Actuator 在 classpath
     * 时注册。
     */
    @Bean
    @ConditionalOnClass(
            name = "org.springframework.boot.actuate.endpoint.web.annotation.WebEndpoint")
    public DubboServiceLifecycleEndpoint dubboServiceLifecycleEndpoint(
            DubboServiceLifecycleManager lifecycleManager) {
        log.info("[Lifecycle] Dubbo service lifecycle actuator endpoint registered");
        return new DubboServiceLifecycleEndpoint(lifecycleManager);
    }
}
