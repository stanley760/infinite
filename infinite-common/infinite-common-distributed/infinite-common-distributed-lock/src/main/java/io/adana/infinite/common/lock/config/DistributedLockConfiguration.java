package io.adana.infinite.common.lock.config;

import io.adana.infinite.common.lock.aop.DistributedLockAdvisor;
import io.adana.infinite.common.lock.aop.DistributedLockInterceptor;
import io.adana.infinite.common.lock.builder.DefaultDistributedLockKeyBuilder;
import io.adana.infinite.common.lock.domain.DistributedLockProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

/**
 * @author sakura
 * @description:
 * @datetime 2023-03-14 14:47
 * @version: 1.0
 */
@AutoConfigureOrder(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@EnableConfigurationProperties(DistributedLockProperties.class)
public class DistributedLockConfiguration {

    private final DistributedLockProperties properties;

    @Bean("defaultDistributedLockKeyBuilder")
    @ConditionalOnMissingBean
    public DefaultDistributedLockKeyBuilder defaultDistributedLockKeyBuilder(BeanFactory beanFactory) {
        return new DefaultDistributedLockKeyBuilder(beanFactory);
    }

    @Bean("distributedLockInterceptor")
    @ConditionalOnMissingBean
    public DistributedLockInterceptor distributedLockInterceptor() {
        // TODO
        return null;
    }

    @Bean("distributedLockAdvisor")
    @ConditionalOnMissingBean
    public DistributedLockAdvisor distributedLockAdvisor(DistributedLockInterceptor distributedLockInterceptor) {
        return new DistributedLockAdvisor(distributedLockInterceptor);
    }
}
