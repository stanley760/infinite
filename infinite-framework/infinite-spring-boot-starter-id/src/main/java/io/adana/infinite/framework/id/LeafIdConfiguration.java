package io.adana.infinite.framework.id;

import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.service.IdGenerator;
import io.adana.infinite.framework.id.service.SnowflakeService;
import io.adana.infinite.framework.id.snowflake.SnowflakeIdGenerator;
import io.adana.infinite.framework.id.snowflake.SnowflakeInitialize;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * @author sakura
 * @description: leaf分布式id自动配置类
 * @datetime 2023-01-03 15:53
 * @version: 1.0
 */
@AutoConfiguration
@EnableConfigurationProperties(LeafProperties.class)
public class LeafIdConfiguration {

    /**
     * Configure for ZooKeeper coordinator
     */
    @Bean
    @ConditionalOnProperty(value = "leaf.coordinator.type", havingValue = "zookeeper", matchIfMissing = true)
    public SnowflakeInitialize zookeeperSnowflakeInitialize(
            LeafProperties leafProperties,
            Object curatorApi,
            Object curator,
            Environment environment) {
        return new SnowflakeInitialize(leafProperties,
                (io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi) curatorApi,
                (org.apache.curator.framework.CuratorFramework) curator,
                environment);
    }

    /**
     * Configure for etcd coordinator
     * Uses the adapter to make etcd compatible with existing SnowflakeInitialize
     */
    @Bean
    @ConditionalOnProperty(value = "leaf.coordinator.type", havingValue = "etcd")
    public SnowflakeInitialize etcdSnowflakeInitialize(
            LeafProperties leafProperties,
            Object etcdAdapter,
            Environment environment) {
        // Pass null for CuratorFramework since etcd doesn't use it
        // The SnowflakeInitialize already handles null CuratorFramework
        return new SnowflakeInitialize(leafProperties,
                (io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi) etcdAdapter,
                null,
                environment);
    }

    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator(
            LeafProperties leafProperties,
            SnowflakeInitialize snowflakeInitialize) {
        return new SnowflakeIdGenerator(leafProperties, snowflakeInitialize);
    }

    @Bean
    public SnowflakeService snowflakeService(IdGenerator snowflakeIdGenerator) {
        return new SnowflakeService(snowflakeIdGenerator);
    }

}
