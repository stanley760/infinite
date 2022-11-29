package io.adana.infinite.common.center.nacos;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.client.NacosPropertySourceLocator;
import io.adana.infinite.common.center.nacos.client.CustomerNacosPropertySourceLocator;
import io.adana.infinite.common.center.nacos.context.AbstractApplicationContextInitializer;
import io.adana.infinite.common.center.nacos.domain.CustomerNacosConfigProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.Objects;

/**
 *
 * @author sakura
 * @date 2022-08-09 09:00
 * @description definition of nacos which load the default configuration, the pattern
 * of yaml,property etc.
 */
@Slf4j
@ConditionalOnProperty(name = {"spring.cloud.nacos.config.enabled"}, matchIfMissing = true)
public class NacosApplicationContextInitializer extends AbstractApplicationContextInitializer {


    @Override
    protected Object afterInitiation(ConfigurableApplicationContext applicationContext, Object bean, String beanName) {
        Objects.requireNonNull(bean, "bean must be not null");
        if (bean instanceof NacosPropertySourceLocator) {
            super.afterInitiation(applicationContext, bean, beanName);
            CustomerNacosConfigProperties properties = applicationContext.getBean(CustomerNacosConfigProperties.class);
            if (Boolean.TRUE.equals(properties.getNacosEnabled())) {
                NacosConfigManager nacosConfigManager = applicationContext.getBean(NacosConfigManager.class);
                return new CustomerNacosPropertySourceLocator(properties, nacosConfigManager);
            }
        }
        return bean;
    }
}
