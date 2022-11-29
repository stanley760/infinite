package io.adana.infinite.common.center.nacos.factory;

import com.alibaba.nacos.api.config.ConfigFactory;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.common.center.nacos.domain.NacosConstant;
import io.adana.infinite.common.center.nacos.service.CustomerNacosConfigService;

import java.lang.reflect.Constructor;
import java.util.Properties;

/**
 * @author sakura
 * @description: get the information of Naming CustomerNacosConfigService
 * @datetime 2022-11-03 16:25
 * @version: 1.0
 */
public class CustomerNacosConfigFactory extends ConfigFactory{


    public CustomerNacosConfigFactory() {
        // document why this constructor is empty
    }

    public static CustomerNacosConfigService createNacosConfigService(Properties properties) throws NacosException {
        try {
            Class<?> clazz = Class.forName("io.adana.infinite.common.center.nacos.service.impl.CustomerConfigServiceImpl");
            Constructor<?> constructor = clazz.getConstructor(Properties.class);
            return (CustomerNacosConfigService) constructor.newInstance(properties);
        } catch (Exception e) {
            throw new NacosException(NacosConstant.SERVER_ERROR_CODE, e);
        }
    }

    public static CustomerNacosConfigService createNacosConfigService(String serverAddr) throws NacosException {
        Properties properties = new Properties();
        properties.put("serverAddr", serverAddr);
        return createNacosConfigService(properties);
    }
}
