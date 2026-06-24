package io.adana.infinite.framework.cache.common.config.beans;

import io.adana.infinite.framework.cache.common.config.CacheAutoConfiguration;
import io.adana.infinite.framework.cache.common.config.init.AbstractCacheInitialize;
import java.util.Arrays;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;

/**
 * @author stanley
 * @description:
 * @date 2025-06-16 15:38
 * @version 1.0
 */
public class BeanDependencyManager implements BeanFactoryPostProcessor {

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory)
            throws BeansException {
        String[] autoInitBeanNames =
                beanFactory.getBeanNamesForType(AbstractCacheInitialize.class, false, false);
        if (autoInitBeanNames != null) {
            BeanDefinition bd =
                    beanFactory.getBeanDefinition(CacheAutoConfiguration.GLOBAL_CACHE_CONFIG_NAME);
            String[] dependsOn = bd.getDependsOn();
            if (dependsOn == null) {
                dependsOn = new String[0];
            }
            int oldLen = dependsOn.length;
            dependsOn = Arrays.copyOf(dependsOn, dependsOn.length + autoInitBeanNames.length);
            System.arraycopy(autoInitBeanNames, 0, dependsOn, oldLen, autoInitBeanNames.length);
            bd.setDependsOn(dependsOn);
        }
    }
}
