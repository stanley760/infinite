package io.adana.infinite.common.lock.config;


import io.adana.infinite.common.dependencies.domain.po.ZookeeperProperties;
import lombok.RequiredArgsConstructor;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

/**
 * @author sakura
 * @date 2023-03-25 16:20
 */
@RequiredArgsConstructor
@AutoConfigureOrder(value = Ordered.HIGHEST_PRECEDENCE)
@EnableConfigurationProperties(ZookeeperProperties.class)
public class ZookeeperLockConfiguration {

    private final ZookeeperProperties properties;

    @Bean(initMethod = "start", destroyMethod = "close")
    @ConditionalOnBean(CuratorFramework.class)
    public CuratorFramework curatorFramework() {
        ExponentialBackoffRetry retry = new ExponentialBackoffRetry(properties.getBaseSleepTimeMills(), properties.getMaxRetries());
        return CuratorFrameworkFactory.builder()
                .connectString(properties.getZkServerNode())
                .sessionTimeoutMs(properties.getSessionTimeoutMills())
                .connectionTimeoutMs(properties.getConnectTimeoutMills())
                .retryPolicy(retry)
                .build();
    }

    // TODO 注入zookeeperLockService
}
