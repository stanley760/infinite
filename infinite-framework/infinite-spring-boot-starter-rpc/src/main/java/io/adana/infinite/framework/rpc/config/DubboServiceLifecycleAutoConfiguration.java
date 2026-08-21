package io.adana.infinite.framework.rpc.config;

import io.adana.infinite.framework.rpc.endpoint.DubboServiceLifecycleEndpoint;
import io.adana.infinite.framework.rpc.manager.DubboServiceLifecycleManager;
import io.adana.infinite.framework.rpc.properties.DubboServiceLifecycleProperties;
import lombok.extern.slf4j.Slf4j;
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
 * Dubbo 服务生命周期管理自动配置
 *
 * <p>装配内容：
 *
 * <ul>
 *   <li>DubboServiceLifecycleManager - 服务上线/下线管理
 *   <li>启动时自动上线监听（auto-online）
 *   <li>Dubbo 服务生命周期 Actuator 端点
 * </ul>
 *
 * <p>注意：上下文传播、访问日志与优雅停机的装配收敛至 {@link DubboFilterChainAutoConfiguration}， 不依赖 Web 环境与本配置的开关。
 *
 * <p>本配置面向 Web 应用（Actuator 端点需要 Web 环境）；纯 Dubbo Provider 中不装配， 优雅停机自动降级为仅等待在途请求（见 {@code
 * DubboFilterChainAutoConfiguration}）。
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

    public DubboServiceLifecycleAutoConfiguration(
            ApplicationContext applicationContext, ApplicationEventPublisher eventPublisher) {
        this.applicationContext = applicationContext;
        this.eventPublisher = eventPublisher;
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
