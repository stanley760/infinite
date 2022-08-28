package io.adana.infinite.common.web.nacos.client;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.nacos.api.config.ConfigService;
import io.adana.infinite.common.web.nacos.domain.DefinedNacosConfigProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;

/**
 * @author sakura
 */
@Slf4j
public class DefinedNacosPropertySourceLocator extends AbstractNacosPropertySourceLocator{

    public DefinedNacosPropertySourceLocator(DefinedNacosConfigProperties definedNacosConfigProperties, NacosConfigManager nacosConfigManager) {
        super(nacosConfigManager, definedNacosConfigProperties);
    }

    @Override
    public PropertySource<?> locate(Environment env) {
        ConfigService configService = this.definedNacosConfigProperties.configServiceInstance();
        if (null == configService) {
            log.warn("no instance of config service found, can't load config from nacos");
            return null;
        }
        this.
        PropertySource<?> locate = super.locate(env);
        return locate;
    }
}
