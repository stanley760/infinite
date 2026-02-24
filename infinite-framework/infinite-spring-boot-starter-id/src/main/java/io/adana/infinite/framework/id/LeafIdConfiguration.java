package io.adana.infinite.framework.id;

import io.adana.infinite.framework.etcd.EtcdGlobalConfiguration;
import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.id.coordinator.CoordinatorApi;
import io.adana.infinite.framework.id.coordinator.EtcdCoordinatorAdapter;
import io.adana.infinite.framework.id.coordinator.ZookeeperCoordinatorAdapter;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.impl.JdbcSegmentRepository;
import io.adana.infinite.framework.id.repository.SegmentRepository;
import io.adana.infinite.framework.id.segment.SegmentIDGen;
import io.adana.infinite.framework.id.service.IdGenerator;
import io.adana.infinite.framework.id.service.SegmentService;
import io.adana.infinite.framework.id.service.SnowflakeService;
import io.adana.infinite.framework.id.snowflake.SnowflakeIdGenerator;
import io.adana.infinite.framework.id.snowflake.SnowflakeInitialize;
import io.adana.infinite.framework.zookeeper.ZkGlobalConfiguration;
import io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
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
@AutoConfigureAfter(value = {EtcdGlobalConfiguration.class, ZkGlobalConfiguration.class})
@EnableConfigurationProperties(LeafProperties.class)
public class LeafIdConfiguration {

    /**
     * ZooKeeper 协调器适配器
     */
    @Bean
    @ConditionalOnProperty(name = "leaf.coordinator.type", havingValue = "zookeeper")
    public CoordinatorApi zookeeperCoordinatorAdapter(@Autowired(required = false) ZookeeperCuratorApi zookeeperCuratorApi) {
        if (zookeeperCuratorApi == null) {
            throw new IllegalStateException("ZookeeperCuratorApi bean is not available. Please ensure infinite.zookeeper.enable=true and zookeeper configuration is correct.");
        }
        return new ZookeeperCoordinatorAdapter(zookeeperCuratorApi);
    }

    /**
     * etcd 协调器适配器
     */
    @Bean
    @ConditionalOnProperty(name = "leaf.coordinator.type", havingValue = "etcd")
    public CoordinatorApi etcdCoordinatorAdapter(
            @Autowired(required = false) EtcdClientApi etcdClient) {
        if (etcdClient == null) {
            throw new IllegalStateException("EtcdClientApi bean is not available. Please ensure infinite.etcd.enable=true and etcd configuration is correct.");
        }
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


    @Bean
    @ConditionalOnProperty(value = "leaf.segment.enable", havingValue = "true")
    public SegmentRepository segmentRepository(LeafProperties leafProperties) {
        return new JdbcSegmentRepository(leafProperties);
    }

    @Bean
    @ConditionalOnProperty(value = "leaf.segment.enable", havingValue = "true")
    public SegmentIDGen segmentIDGen(SegmentRepository segmentRepository) {
        return new SegmentIDGen(segmentRepository);
    }

    @Bean
    @ConditionalOnProperty(value = "leaf.segment.enable", havingValue = "true")
    public SegmentService segmentService(
            LeafProperties leafProperties,
            SegmentIDGen segmentIDGen) {
        return new SegmentService(leafProperties, segmentIDGen);
    }

}
