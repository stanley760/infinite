package io.adana.infinite.framework.etcd;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.etcd.service.EtcdClientServiceImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

/**
 * @author sakura
 * @description etcd global configuration
 * @date 2024-02-11
 */
@Configuration
@ComponentScan(basePackageClasses = EtcdGlobalConfiguration.class)
@ConditionalOnProperty(value = "infinite.etcd.enable", havingValue = "true")
@EnableConfigurationProperties(EtcdProperties.class)
public class EtcdGlobalConfiguration {

    private final EtcdProperties etcdProperties;

    private final org.springframework.core.env.Environment env;

    public EtcdGlobalConfiguration(EtcdProperties etcdProperties,
                                    org.springframework.core.env.Environment env) {
        this.etcdProperties = etcdProperties;
        this.env = env;
    }

    /**
     * Initialize etcd client
     *
     * @return {@link EtcdClientServiceImpl}
     */
    @Bean(initMethod = "init", destroyMethod = "close")
    @ConditionalOnMissingBean
    public EtcdClientServiceImpl etcdClient() {
        Objects.requireNonNull(etcdProperties, "etcd properties cannot be null");
        return new EtcdClientServiceImpl(etcdProperties, env);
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
