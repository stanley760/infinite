package io.adana.infinite.framework.id;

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
import io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * leaf 分布式 id 自动配置类。
 *
 * <p>etcd / zookeeper 两个 starter 在本模块均为 optional 依赖，消费方按 {@code infinite.id.coordinator.type}
 * 引入其中之一即可：类型为 {@code zookeeper} 时引入 infinite-spring-boot-starter-zookeeper；类型为 {@code etcd} 时引入
 * infinite-spring-boot-starter-etcd。
 *
 * <p><b>本类（外层）禁止直接引用 etcd/zookeeper 的 Class</b>：注解中的 Class 引用在生成 bean
 * 名阶段即需解析，方法签名在反射扫描时也会触发类加载，依赖缺失的消费方会直接启动失败（如 {@code Could not find class
 * ...ZkGlobalConfiguration}）。对可选依赖的引用只能出现在带 {@code @ConditionalOnClass(name =
 * ...)}（字符串形式）的嵌套配置类内部——缺类时条件在 ASM 元数据阶段 即短路，嵌套类永不被加载。
 *
 * <p>与 EtcdGlobalConfiguration / ZkGlobalConfiguration 的先后顺序通过 {@code
 * META-INF/spring-autoconfigure-metadata.properties} 以字符串声明，同样不触发类加载。
 *
 * @author sakura
 * @description: leaf分布式id自动配置类
 * @date 2023-01-03 15:53
 * @version 1.0
 */
@AutoConfiguration
@EnableConfigurationProperties(LeafProperties.class)
public class LeafIdConfiguration {

    /**
     * Snowflake 初始化。
     *
     * <p>用 {@link ObjectProvider} 延迟解析 {@link CoordinatorApi}，在协调器适配器未装配（未引入 对应 starter 或 {@code
     * infinite.id.coordinator.type} 配错）时给出明确错误，而非 NoSuchBeanDefinition。
     */
    @Bean
    @ConditionalOnProperty(
            value = "infinite.id.enable",
            havingValue = "true",
            matchIfMissing = true)
    public SnowflakeInitialize snowflakeInitialize(
            LeafProperties leafProperties,
            ObjectProvider<CoordinatorApi> coordinator,
            Environment environment) {
        CoordinatorApi api = coordinator.getIfAvailable();
        if (api == null) {
            throw new IllegalStateException(
                    "No CoordinatorApi bean is available. Please introduce"
                            + " infinite-spring-boot-starter-etcd or"
                            + " infinite-spring-boot-starter-zookeeper matching"
                            + " infinite.id.coordinator.type, and ensure the corresponding"
                            + " infinite.etcd.enable / infinite.zookeeper.enable is true.");
        }
        return new SnowflakeInitialize(leafProperties, api, environment);
    }

    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator(
            LeafProperties leafProperties, SnowflakeInitialize snowflakeInitialize) {
        return new SnowflakeIdGenerator(leafProperties, snowflakeInitialize);
    }

    @Bean
    public SnowflakeService snowflakeService(IdGenerator snowflakeIdGenerator) {
        return new SnowflakeService(snowflakeIdGenerator);
    }

    @Bean
    @ConditionalOnProperty(value = "infinite.id.segment.enable", havingValue = "true")
    public SegmentRepository segmentRepository(LeafProperties leafProperties) {
        return new JdbcSegmentRepository(leafProperties);
    }

    @Bean
    @ConditionalOnProperty(value = "infinite.id.segment.enable", havingValue = "true")
    public SegmentIDGen segmentIDGen(SegmentRepository segmentRepository) {
        return new SegmentIDGen(segmentRepository);
    }

    @Bean
    @ConditionalOnProperty(value = "infinite.id.segment.enable", havingValue = "true")
    public SegmentService segmentService(LeafProperties leafProperties, SegmentIDGen segmentIDGen) {
        return new SegmentService(leafProperties, segmentIDGen);
    }

    /** ZooKeeper 协调器装配：仅在 zookeeper starter 位于 classpath 且类型匹配时生效。 */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "io.adana.infinite.framework.zookeeper.api.ZookeeperCuratorApi")
    @ConditionalOnProperty(name = "infinite.id.coordinator.type", havingValue = "zookeeper")
    static class ZookeeperCoordinatorConfiguration {

        @Bean
        public CoordinatorApi zookeeperCoordinatorAdapter(
                ObjectProvider<ZookeeperCuratorApi> zookeeperCuratorApi) {
            ZookeeperCuratorApi curator = zookeeperCuratorApi.getIfAvailable();
            if (curator == null) {
                throw new IllegalStateException(
                        "ZookeeperCuratorApi bean is not available. Please ensure"
                                + " infinite.zookeeper.enable=true and zookeeper"
                                + " configuration is correct.");
            }
            return new ZookeeperCoordinatorAdapter(curator);
        }
    }

    /** etcd 协调器装配：仅在 etcd starter 位于 classpath 且类型匹配时生效。 */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "io.adana.infinite.framework.etcd.api.EtcdClientApi")
    @ConditionalOnProperty(name = "infinite.id.coordinator.type", havingValue = "etcd")
    static class EtcdCoordinatorConfiguration {

        @Bean
        public CoordinatorApi etcdCoordinatorAdapter(ObjectProvider<EtcdClientApi> etcdClient) {
            EtcdClientApi client = etcdClient.getIfAvailable();
            if (client == null) {
                throw new IllegalStateException(
                        "EtcdClientApi bean is not available. Please ensure"
                                + " infinite.etcd.enable=true and etcd configuration"
                                + " is correct.");
            }
            return new EtcdCoordinatorAdapter(client);
        }
    }
}
