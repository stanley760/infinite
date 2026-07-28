package io.adana.infinite.framework.rpc.config.dubbo;

import static java.util.Collections.emptySet;
import static org.apache.dubbo.spring.boot.util.DubboUtils.*;

import feign.Feign;
import io.adana.infinite.framework.rpc.factory.dubbo.DubboFeignBuilder;
import io.adana.infinite.framework.rpc.factory.dubbo.DubboFeignProviderBeanPostProcessor;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.AbstractConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;

/**
 * Dubbo配置
 *
 * @author pangu
 */
@Slf4j
@Configuration
@ConditionalOnProperty(
        prefix = DUBBO_PREFIX,
        name = "enabled",
        matchIfMissing = true,
        havingValue = "true")
@ConditionalOnClass(AbstractConfig.class)
public class DubboFeignConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = DUBBO_SCAN_PREFIX, name = BASE_PACKAGES_PROPERTY_NAME)
    @ConditionalOnClass(ConfigurationPropertySources.class)
    public DubboFeignProviderBeanPostProcessor dubboFeignProviderBeanPostProcessor(
            Environment environment) {
        Set<String> packagesToScan =
                environment.getProperty(
                        DUBBO_SCAN_PREFIX + BASE_PACKAGES_PROPERTY_NAME, Set.class, emptySet());
        return new DubboFeignProviderBeanPostProcessor(packagesToScan);
    }

    @Bean
    @Primary
    public Feign.Builder feignDubboBuilder(ApplicationContext applicationContext) {
        DubboFeignBuilder builder = new DubboFeignBuilder();
        builder.setApplicationContext(applicationContext);
        return builder;
    }
}
