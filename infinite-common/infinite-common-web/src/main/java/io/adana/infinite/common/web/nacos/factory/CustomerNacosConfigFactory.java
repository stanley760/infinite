package io.adana.infinite.common.web.nacos.factory;

import com.alibaba.nacos.api.config.ConfigFactory;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.common.web.domain.consts.CommonBzConstant;
import io.adana.infinite.common.web.nacos.service.CustomerNacosConfigService;
import io.adana.infinite.common.web.nacos.service.impl.CustomerConfigServiceImpl;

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
    }

    public static CustomerNacosConfigService createNacosConfigService(Properties properties) throws NacosException {
        Class<CustomerConfigServiceImpl> clazz = CustomerConfigServiceImpl.class;
        try {
            Constructor<CustomerConfigServiceImpl> constructor = clazz.getConstructor(Properties.class);
            return constructor.newInstance(properties);
        } catch (Exception e) {
            throw new NacosException(CommonBzConstant.SERVER_ERROR_CODE, e);
        }

    }

    public static CustomerNacosConfigService createNacosConfigService(String serverAddr) throws NacosException {
        Properties properties = new Properties();
        properties.put("serverAddr", serverAddr);
        return createNacosConfigService(properties);
    }
}
