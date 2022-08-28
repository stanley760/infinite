package io.adana.infinite.common.web.nacos.client;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.NacosConfigProperties;
import com.alibaba.cloud.nacos.client.NacosPropertySourceBuilder;
import com.alibaba.cloud.nacos.client.NacosPropertySourceLocator;
import io.adana.infinite.common.web.nacos.domain.DefinedNacosConfigProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.util.CollectionUtils;

import java.lang.reflect.Method;
import java.util.List;

/**
 * @author sakura
 */
@Slf4j
public abstract class AbstractNacosPropertySourceLocator extends NacosPropertySourceLocator {

    protected NacosPropertySourceBuilder nacosPropertySourceBuilder;

    protected DefinedNacosConfigProperties definedNacosConfigProperties;


    protected AbstractNacosPropertySourceLocator(NacosConfigManager nacosConfigManager, NacosPropertySourceBuilder nacosPropertySourceBuilder, DefinedNacosConfigProperties customNacosConfigProperties) {
        super(nacosConfigManager);
        this.nacosPropertySourceBuilder = nacosPropertySourceBuilder;
        this.definedNacosConfigProperties = customNacosConfigProperties;
    }

    protected AbstractNacosPropertySourceLocator(NacosConfigManager nacosConfigManager, DefinedNacosConfigProperties customNacosConfigProperties) {
        super(nacosConfigManager);
        this.definedNacosConfigProperties = customNacosConfigProperties;
    }


    /**
     * load shared configuration.
     */
    protected void loadSharedConfiguration(
            CompositePropertySource compositePropertySource) {
        List<NacosConfigProperties.Config> sharedConfigs = definedNacosConfigProperties
                .getSharedConfigs();
        if (!CollectionUtils.isEmpty(sharedConfigs)) {

            checkConfiguration(sharedConfigs, "shared-configs");
            loadNacosConfiguration(compositePropertySource, sharedConfigs);
        }
    }

    /**
     * load extensional configuration.
     */
    protected void loadExtConfiguration(CompositePropertySource compositePropertySource) {
        List<DefinedNacosConfigProperties.Config> extConfigs = definedNacosConfigProperties
                .getConfigs();
        if (!CollectionUtils.isEmpty(extConfigs)) {
            getSuperMethodByReflect("checkConfiguration", );

            checkConfiguration(extConfigs, "extension-configs");
            loadNacosConfiguration(compositePropertySource, extConfigs);
        }
    }


    private void getSuperMethodByReflect(String methodName, Class[] args) {
        Class<? extends AbstractNacosPropertySourceLocator> clazz = this.getClass();
        Class<?> superclass = clazz.getSuperclass();

        Method[] methods = superclass.getMethods();
        for (Method method : methods) {
            try {
                Method declaredMethod = superclass.getDeclaredMethod(methodName,null);
                declaredMethod.setAccessible(true);
                declaredMethod.invoke(superclass, (Object) args);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

    }
}
