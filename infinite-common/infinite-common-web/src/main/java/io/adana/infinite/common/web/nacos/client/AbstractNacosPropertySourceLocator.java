package io.adana.infinite.common.web.nacos.client;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.client.NacosPropertySourceBuilder;
import com.alibaba.cloud.nacos.client.NacosPropertySourceLocator;
import io.adana.infinite.common.web.nacos.domain.CustomerNacosConfigProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * @author sakura
 */
@Slf4j
public abstract class AbstractNacosPropertySourceLocator extends NacosPropertySourceLocator {

    protected NacosPropertySourceBuilder nacosPropertySourceBuilder;

    protected CustomerNacosConfigProperties customNacosConfigProperties;


    protected AbstractNacosPropertySourceLocator(NacosConfigManager nacosConfigManager, NacosPropertySourceBuilder nacosPropertySourceBuilder, CustomerNacosConfigProperties customNacosConfigProperties) {
        super(nacosConfigManager);
        this.nacosPropertySourceBuilder = nacosPropertySourceBuilder;
        this.customNacosConfigProperties = customNacosConfigProperties;
    }

    protected AbstractNacosPropertySourceLocator(NacosConfigManager nacosConfigManager, CustomerNacosConfigProperties customNacosConfigProperties) {
        super(nacosConfigManager);
        this.customNacosConfigProperties = customNacosConfigProperties;
    }


    /**
     * load shared configuration.
     */
    protected void loadSharedConfiguration(
            CompositePropertySource compositePropertySource) {
        List<CustomerNacosConfigProperties.Config> sharedConfigs = customNacosConfigProperties
                .getSharedConfigs();
        if (!CollectionUtils.isEmpty(sharedConfigs)) {

//            checkConfiguration(sharedConfigs, "shared-configs");
//            loadNacosConfiguration(compositePropertySource, sharedConfigs);
        }
    }

    /**
     * load extensional configuration.
     */
    protected void loadExtConfiguration(CompositePropertySource compositePropertySource) {
        List<CustomerNacosConfigProperties.Config> extConfigs = customNacosConfigProperties
                .getConfigs();
        if (!CollectionUtils.isEmpty(extConfigs)) {
//            checkConfiguration(extConfigs, "extension-configs");
//            loadNacosConfiguration(compositePropertySource, extConfigs);
        }
    }


    public static void main(String[] args) throws InstantiationException, IllegalAccessException, InvocationTargetException, NoSuchMethodException {
        Class<NacosPropertySourceLocator> locatorClass = NacosPropertySourceLocator.class;
        Method[] methods = ReflectionUtils.getDeclaredMethods(locatorClass);
        for (Method method : methods) {
            String name = method.getName();
            if (StringUtils.equals(name, "checkConfiguration")) {
//                NacosPropertySourceLocator nacosPropertySourceLocator = locatorClass.newInstance();
//                method.invoke(nacosPropertySourceLocator, "extension-configs");
            }
        }
    }
}
