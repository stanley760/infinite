package io.adana.infinite.framework.etcd;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.etcd.service.EtcdClientServiceImpl;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * etcd global configuration
 *
 * @author sakura
 * @date 2024-02-11
 */
@AutoConfiguration
@ConditionalOnProperty(value = "infinite.etcd.enable", havingValue = "true")
@EnableConfigurationProperties(EtcdProperties.class)
public class EtcdGlobalConfiguration {

    private final EtcdProperties etcdProperties;

    public EtcdGlobalConfiguration(EtcdProperties etcdProperties) {
        this.etcdProperties = etcdProperties;
    }

    /**
     * Initialize etcd client
     *
     * @param meterRegistryProvider optional Micrometer registry provider (absent without actuator)
     * @return {@link EtcdClientServiceImpl}
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean(EtcdClientApi.class)
    public EtcdClientServiceImpl etcdClient(ObjectProvider<MeterRegistry> meterRegistryProvider) {
        Objects.requireNonNull(etcdProperties, "etcd properties cannot be null");
        return new EtcdClientServiceImpl(etcdProperties, meterRegistryProvider.getIfAvailable());
    }

    /**
     * etcd client API bean
     *
     * @param etcdClient the etcd client implementation
     * @return {@link EtcdClientApi}
     */
    @Bean
    @ConditionalOnMissingBean
    public EtcdClientApi etcdClientApi(EtcdClientServiceImpl etcdClient) {
        return etcdClient;
    }
}
