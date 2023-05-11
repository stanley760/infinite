package io.adana.infinite.common.middleware.zookeeper;

import io.adana.infinite.common.middleware.zookeeper.domain.ZookeeperProperties;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;


/**
 * @author sakura
 * @description zookeeper global configuration.
 */
@Configuration
@EnableConfigurationProperties(ZookeeperProperties.class)
@ComponentScan(basePackageClasses = ZkGlobalConfiguration.class)
public class ZkGlobalConfiguration {

    private final ZookeeperProperties zkProperties;

    public ZkGlobalConfiguration(ZookeeperProperties zkProperties) {
        this.zkProperties = zkProperties;
    }

    /**
     * init some configurations about zookeeper curator
     *
     * @return {@link CuratorFramework}
     */
    @Bean(initMethod = "start", destroyMethod = "close")
    public CuratorFramework curatorFramework() {
        Objects.requireNonNull(zkProperties, "zookeepr properties can not load in configuration center");
        return CuratorFrameworkFactory.builder()
                .connectString(zkProperties.getZkServerNode())
                .sessionTimeoutMs(zkProperties.getSessionTimeoutMills())
                .connectionTimeoutMs(zkProperties.getConnectTimeoutMills())
                .retryPolicy(new ExponentialBackoffRetry(zkProperties.getBaseSleepTimeMills(), zkProperties.getMaxRetries()))
                .build();
    }
}
