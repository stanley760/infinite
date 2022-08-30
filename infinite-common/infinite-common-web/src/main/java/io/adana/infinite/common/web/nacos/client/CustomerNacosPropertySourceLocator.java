package io.adana.infinite.common.web.nacos.client;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.nacos.api.config.ConfigService;
import io.adana.infinite.common.web.nacos.domain.CustomerNacosConfigProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;

/**
 * @author sakura
 */
@Slf4j
public class CustomerNacosPropertySourceLocator extends AbstractNacosPropertySourceLocator{

    public CustomerNacosPropertySourceLocator(CustomerNacosConfigProperties properties, NacosConfigManager nacosConfigManager) {
        super(nacosConfigManager, properties);
    }

    @Override
    public PropertySource<?> locate(Environment env) {
        ConfigService configService = this.customNacosConfigProperties.configServiceInstance();
        if (null == configService) {
            log.warn("no instance of config service found, can't load config from nacos");
            return null;
        }
        return super.locate(env);
    }
}
