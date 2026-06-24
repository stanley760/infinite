package io.adana.infinite.framework.zookeeper;

import io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi;
import io.adana.infinite.framework.zookeeper.domain.ZookeeperProperties;
import io.adana.infinite.framework.zookeeper.service.ZkCuratorService;
import java.util.Objects;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * @author sakura
 * @description zookeeper global configuration.
 */
@AutoConfiguration
@ConditionalOnProperty(value = "infinite.zookeeper.enable", havingValue = "true")
@EnableConfigurationProperties(ZookeeperProperties.class)
public class ZkGlobalConfiguration {

    private final ZookeeperProperties zkProperties;

    private final Environment env;

    @Autowired
    public ZkGlobalConfiguration(ZookeeperProperties zkProperties, Environment env) {
        this.zkProperties = zkProperties;
        this.env = env;
    }

    /**
     * init some configurations about zookeeper curator
     *
     * @return {@link CuratorFramework}
     */
    @Bean(initMethod = "start", destroyMethod = "close")
    public CuratorFramework curatorFramework() {
        Objects.requireNonNull(
                zkProperties, "zookeepr properties can not load in configuration center");
        return CuratorFrameworkFactory.builder()
                .connectString(zkProperties.getNodes())
                .sessionTimeoutMs(zkProperties.getSessionTimeout())
                .connectionTimeoutMs(zkProperties.getConnectTimeout())
                .retryPolicy(
                        new ExponentialBackoffRetry(
                                zkProperties.getBaseSleepTime(), zkProperties.getMaxRetries()))
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public ZookeeperCuratorApi zookeeperCuratorApi(CuratorFramework framework) {
        return new ZkCuratorService(framework, env);
    }
}
