package io.adana.infinite.common.web.nacos;


import io.adana.infinite.common.web.nacos.client.CustomerNacosPropertySourceLocator;
import io.adana.infinite.common.web.nacos.domain.CustomerNacosConfigProperties;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

/**
 * @author sakura
 * @date
 */
@AutoConfigureOrder(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(name = "spring.cloud.nacos.config.enabled", matchIfMissing = true)
public class CustomerNacosConfigBootstrapConfiguration{


    @Bean
    @ConditionalOnMissingBean
    public CustomerNacosConfigProperties customerNacosConfigProperties() {
        return new CustomerNacosConfigProperties();
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = {"spring.cloud.nacos.config.enabled"}, havingValue = "false")
    public CustomerNacosPropertySourceLocator customerNacosPropertySourceLocator(
            CustomerNacosConfigProperties nacosConfigProperties) {
        return new CustomerNacosPropertySourceLocator(nacosConfigProperties, null);
    }
}
