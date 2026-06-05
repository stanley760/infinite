package io.adana.infinite.framework.cache.aop;

import io.adana.infinite.framework.cache.config.ConfigMap;
import lombok.Setter;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.AbstractBeanFactoryPointcutAdvisor;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * @author stanley
 * @description:
 * @date 2025-06-20 9:30
 * @version 1.0
 */
@Setter
public class CacheAdvisor<K, V> extends AbstractBeanFactoryPointcutAdvisor {

    public static final String CACHE_ADVISOR_BEAN_NAME = "cache2.internalCacheAdvisor";

    @Autowired
    private ConfigMap<K, V> configMap;

    private String[] basePackages;

    @Override
    public Pointcut getPointcut() {
        CachePointcut<K, V> pointcut = new CachePointcut<>(basePackages);
        pointcut.setConfigMap(configMap);
        return pointcut;
    }

}
