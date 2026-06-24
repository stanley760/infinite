package io.adana.infinite.framework.nacos.factory;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.framework.nacos.service.CustomerNacosConfigService;
import java.util.Properties;

/**
 * @author ywb
 * @description: Customized NacosFactory.
 * @date 2022-11-03 16:22
 * @version 1.0
 */
public class CustomerNacosFactory extends NacosFactory {

    public CustomerNacosFactory() {
        // nothing
    }

    public static CustomerNacosConfigService createNacosConfigService(Properties properties)
            throws NacosException {
        return CustomerNacosConfigFactory.createNacosConfigService(properties);
    }

    public static CustomerNacosConfigService createNacosConfigService(String serverAddr)
            throws NacosException {
        return CustomerNacosConfigFactory.createNacosConfigService(serverAddr);
    }
}
