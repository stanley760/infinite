package io.adana.infinite.common.lock.config;

import io.adana.infinite.common.dependencies.domain.po.ZookeeperProperties;
import io.adana.infinite.common.lock.aop.DistributedLockAdvisor;
import io.adana.infinite.common.lock.aop.DistributedLockInterceptor;
import io.adana.infinite.common.lock.builder.DefaultDistributedLockKeyBuilder;
import io.adana.infinite.common.lock.builder.DistributedLockKeyBuilder;
import io.adana.infinite.common.lock.domain.DistributedLockProperties;
import lombok.RequiredArgsConstructor;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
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
@EnableConfigurationProperties(value = {DistributedLockProperties.class, ZookeeperProperties.class})
public class DistributedLockConfiguration {

    private final DistributedLockProperties lockProperties;

    private final ZookeeperProperties zkProperties;

    /**
     * create a Zookeeper framework-style client
     *
     * @return {@link CuratorFramework}
     */
    @Bean(initMethod = "start", destroyMethod = "close")
    @ConditionalOnBean(CuratorFramework.class)
    public CuratorFramework curatorFramework() {

        return CuratorFrameworkFactory.builder()
                .connectString(zkProperties.getZkServerNode())
                .sessionTimeoutMs(zkProperties.getSessionTimeoutMills())
                .connectionTimeoutMs(zkProperties.getConnectTimeoutMills())
                .retryPolicy(new ExponentialBackoffRetry(zkProperties.getBaseSleepTimeMills(), zkProperties.getMaxRetries()))
                .build();
    }


    @Bean("defaultDistributedLockKeyBuilder")
    @ConditionalOnMissingBean
    public DefaultDistributedLockKeyBuilder defaultDistributedLockKeyBuilder(BeanFactory beanFactory) {
        return new DefaultDistributedLockKeyBuilder(beanFactory);
    }

    @Bean("distributedLockInterceptor")
    @ConditionalOnMissingBean
    public DistributedLockInterceptor distributedLockInterceptor(DistributedLockKeyBuilder keyBuilder) {
        // todo
        //return new DistributedLockInterceptor(lockProperties, keyBuilder);
        return null;
    }

    @Bean("distributedLockAdvisor")
    @ConditionalOnMissingBean
    public DistributedLockAdvisor distributedLockAdvisor(DistributedLockInterceptor distributedLockInterceptor) {
        return new DistributedLockAdvisor(distributedLockInterceptor);
    }
}
