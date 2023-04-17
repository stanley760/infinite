package io.adana.infinite.common.middleware;

import io.adana.infinite.common.middleware.domain.ZookeeperProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import java.util.Objects;

/**
 * @author sakura
 * @description zookeeper global configuration.
 */
@Configuration
@EnableConfigurationProperties
@ComponentScan(basePackageClasses = ZkGlobalConfiguration.class)
public class ZkGlobalConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ZookeeperProperties zkProperties() {
        return new ZookeeperProperties();
    }

    /**
     * init some configurations about zookeeper curator
     *
     * @return {@link CuratorFramework}
     */
    @Bean(initMethod = "start", destroyMethod = "close")
    @ConditionalOnBean(CuratorFramework.class)
    public CuratorFramework curatorFramework(ZookeeperProperties zkProperties) {
        Objects.requireNonNull(zkProperties, "zookeepr properties can not load in configuration center");
        return CuratorFrameworkFactory.builder()
                .connectString(zkProperties.getZkServerNode())
                .sessionTimeoutMs(zkProperties.getSessionTimeoutMills())
                .connectionTimeoutMs(zkProperties.getConnectTimeoutMills())
                .retryPolicy(new ExponentialBackoffRetry(zkProperties.getBaseSleepTimeMills(), zkProperties.getMaxRetries()))
                .build();
    }
}
