package io.adana.infinite.framework.id;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.id.coordinator.CoordinatorApi;
import io.adana.infinite.framework.id.coordinator.EtcdCoordinatorAdapter;
import io.adana.infinite.framework.id.coordinator.ZookeeperCoordinatorAdapter;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.service.IdGenerator;
import io.adana.infinite.framework.id.service.SnowflakeService;
import io.adana.infinite.framework.id.snowflake.SnowflakeIdGenerator;
import io.adana.infinite.framework.id.snowflake.SnowflakeInitialize;
import io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi;
import org.springframework.boot.autoconfigure.AutoConfiguration;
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
     * ZooKeeper 协调器适配器
     */
    @Bean
    @ConditionalOnProperty(value = "leaf.coordinator.type", havingValue = "zookeeper", matchIfMissing = true)
    public ZookeeperCoordinatorAdapter zookeeperCoordinatorAdapter(ZookeeperCuratorApi zookeeperCuratorApi) {
        return new ZookeeperCoordinatorAdapter(zookeeperCuratorApi);
    }

    /**
     * etcd 协调器适配器
     */
    @Bean
    @ConditionalOnProperty(value = "leaf.coordinator.type", havingValue = "etcd")
    public EtcdCoordinatorAdapter etcdCoordinatorAdapter(
            EtcdClientApi etcdClient) {
        return new EtcdCoordinatorAdapter(etcdClient);
    }

    /**
     * SnowflakeInitialize
     */
    @Bean
    @ConditionalOnProperty(value = "leaf.enable", havingValue = "true", matchIfMissing = true)
    public SnowflakeInitialize snowflakeInitialize(
            LeafProperties leafProperties,
            CoordinatorApi coordinator,
            Environment environment) {
        return new SnowflakeInitialize(leafProperties, coordinator, environment);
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
