package io.adana.infinite.common.center.nacos.client;

import com.alibaba.cloud.nacos.NacosConfigProperties;
import io.adana.infinite.common.center.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.common.center.nacos.domain.NacosConstant;
import io.adana.infinite.common.center.nacos.domain.SymbolConstant;
import io.adana.infinite.common.center.nacos.service.CustomerNacosConfigService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;

/**
 * @author sakura
 * @description: project definitional locator
 * @datetime 2022-11-04 15:38
 * @version: 1.0
 */
@Order(0)
@Slf4j
public class ProjectNacosPropertySourceLocator extends AbstractNacosPropertySourceLocator{

    public ProjectNacosPropertySourceLocator(CustomerNacosConfigProperties customerNacosConfigProperties, NacosConfigProperties nacosConfigProperties) {
        super(customerNacosConfigProperties, nacosConfigProperties);
    }

    @Override
    public PropertySource<?> locate(Environment env) {
        CustomerNacosConfigService configService = this.customerNacosConfigProperties.configServiceInstance();

        if (null == configService) {
            log.error("no instance of config service found, can't load config from nacos");
            return null;
        } else {
            this.nacosPropertySourceBuilder = new CustomerNacosPropertySourceBuilder(configService, this.customerNacosConfigProperties.getTimeout());
            String name = NacosConstant.PROJECT_COMMON_NAME + SymbolConstant.SYMBOL_UNDERLINE + NacosConstant.NACOS;
            CompositePropertySource composite = new CompositePropertySource(StringUtils.upperCase(name));
            // load shared configuration.
            this.loadSharedConfigurationCopy(composite);
            // load extension configuration.
            this.loadExtConfigurationCopy(composite);
            return composite;
        }
    }
}
