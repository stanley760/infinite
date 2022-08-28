package io.adana.infinite.common.web.nacos.context;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.client.NacosPropertySourceLocator;
import io.adana.infinite.common.web.context.AbstractApplicationContextInitializer;
import io.adana.infinite.common.web.nacos.client.DefinedNacosPropertySourceLocator;
import io.adana.infinite.common.web.nacos.domain.DefinedNacosConfigProperties;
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
    protected Object afterInitialization(ConfigurableApplicationContext application, Object bean, String beanName) {
        Objects.requireNonNull(bean, "bean must be not null");
        if (bean instanceof NacosPropertySourceLocator) {
            DefinedNacosConfigProperties definedNacosConfigProperties = application.getBean(DefinedNacosConfigProperties.class);
            if (definedNacosConfigProperties.getNacosEnabled()) {
                NacosConfigManager nacosConfigManager = application.getBean(NacosConfigManager.class);
                return new DefinedNacosPropertySourceLocator(definedNacosConfigProperties, nacosConfigManager);
            }
        }
        return bean;
    }
}
