package io.adana.infinite.framework.nacos.config;

import com.alibaba.cloud.nacos.NacosConfigProperties;
import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * Spring Boot 3.x Nacos 配置自动装配。
 * <p>
 * 旧版使用 BootstrapConfiguration + PropertySourceLocator（bootstrap 上下文），
 * Spring Boot 3.x 移除了 bootstrap 上下文，改为 spring.config.import 机制。
 * 此配置类在 Spring Boot 主上下文中加载额外的共享/扩展配置。
 *
 * @author sakura
 */
@Slf4j
@Configuration
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(name = "spring.cloud.nacos.config.enabled", matchIfMissing = true)
public class NacosConfigAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public CustomerNacosConfigProperties customerNacosConfigProperties() {
        return new CustomerNacosConfigProperties();
    }

    /**
     * 当 spring.config.import 机制加载完主配置后，
     * 此 Loader负责加载额外的共享配置和扩展配置。
     */
    @Bean
    @ConditionalOnMissingBean
    public NacosExtraConfigLoader nacosExtraConfigLoader(CustomerNacosConfigProperties properties,
                                                         NacosConfigProperties nacosConfigProperties) {
        return new NacosExtraConfigLoader(properties, nacosConfigProperties);
    }
}
