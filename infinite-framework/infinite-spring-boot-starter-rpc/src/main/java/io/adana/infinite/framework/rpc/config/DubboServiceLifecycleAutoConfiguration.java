package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter;
import io.adana.infinite.framework.rpc.filter.InFlightRequestFilter;
import io.adana.infinite.framework.rpc.manager.DubboGracefulShutdownManager;
import io.adana.infinite.framework.rpc.manager.DubboServiceLifecycleManager;
import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.spring.ServiceBean;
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
     * 注入 Dubbo ApplicationConfig 激活参数
     *
     * <p>{@code ContextPropagationConsumerFilter} 和 {@code InFlightRequestFilter} 使用
     * {@code @Activate(value=...)} 条件激活，需要 URL 中包含对应参数。 本 Bean 在 ApplicationConfig.parameters
     * 中注入这些参数。
     */
    @Bean
    public ApplicationConfig rpcLifecycleApplicationConfig() {
        ApplicationConfig config = new ApplicationConfig();
        Map<String, String> params = new HashMap<>();

        // 上下文传播：lifecycle.enabled 默认 true
        if (properties.getLifecycle().isEnabled()) {
            params.put("infinite.context.propagation.enabled", "true");
        }

        // 优雅停机：graceful-shutdown.enabled 默认 true
        if (properties.getGracefulShutdown().isEnabled()) {
            params.put("infinite.graceful.shutdown.enabled", "true");
        }

        config.setParameters(params);
        return config;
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
}
