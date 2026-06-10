package io.adana.infinite.framework.rpc.config;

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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Dubbo 服务生命周期管理自动配置
 *
 * @author infinite
 */
@Slf4j
@Configuration
@ConditionalOnWebApplication
@ConditionalOnClass(ServiceBean.class)
@ConditionalOnProperty(prefix = "infinite.rpc.lifecycle", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(DubboServiceLifecycleProperties.class)
public class DubboServiceLifecycleAutoConfiguration {

    private final ApplicationContext applicationContext;
    private final ApplicationEventPublisher eventPublisher;

    public DubboServiceLifecycleAutoConfiguration(DubboServiceLifecycleProperties properties,
                                                 ApplicationContext applicationContext,
                                                 ApplicationEventPublisher eventPublisher) {
        this.applicationContext = applicationContext;
        this.eventPublisher = eventPublisher;
        log.info("Dubbo Service Lifecycle Management enabled: {}", properties.getLifecycle().isEnabled());
    }

    /**
     * 配置 Dubbo 服务生命周期管理器
     *
     * @return DubboServiceLifecycleManager
     */
    @Bean
    public DubboServiceLifecycleManager dubboServiceLifecycleManager() {
        return new DubboServiceLifecycleManager(applicationContext, eventPublisher);
    }
}
