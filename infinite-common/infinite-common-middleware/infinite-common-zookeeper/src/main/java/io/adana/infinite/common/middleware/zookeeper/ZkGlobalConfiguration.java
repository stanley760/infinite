package io.adana.infinite.common.middleware.zookeeper;

import io.adana.infinite.common.middleware.zookeeper.api.ZookeeperCuratorApi;
import io.adana.infinite.common.middleware.zookeeper.domain.ZookeeperProperties;
import io.adana.infinite.common.middleware.zookeeper.service.ZkCuratorService;
import lombok.RequiredArgsConstructor;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Objects;


/**
 * @author sakura
 * @description zookeeper global configuration.
 */
@Configuration
@ComponentScan(basePackageClasses = ZkGlobalConfiguration.class)
@ConditionalOnProperty(value = "infinite.zookeeper.enable",havingValue = "true")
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
        Objects.requireNonNull(zkProperties, "zookeepr properties can not load in configuration center");
        return CuratorFrameworkFactory.builder()
                .connectString(zkProperties.getNodes())
                .sessionTimeoutMs(zkProperties.getSessionTimeout())
                .connectionTimeoutMs(zkProperties.getConnectTimeout())
                .retryPolicy(new ExponentialBackoffRetry(zkProperties.getBaseSleepTime(), zkProperties.getMaxRetries()))
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public ZookeeperCuratorApi zookeeperTemplate(CuratorFramework framework) {
        return new ZkCuratorService(framework, env);
    }
}

