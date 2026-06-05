package io.adana.infinite.framework.cache.context;

import org.springframework.context.ApplicationContext;

/**
 * @author ywb
 * @description: Spring Context工厂实现
 * @date 2025-06-19 9:50
 * @version 1.0
 */
public class SpringCacheContextFactory<K, V> implements CacheContextFactory<K, V> {

    private final ApplicationContext applicationContext;

    public SpringCacheContextFactory(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public CacheInvokeContext<K, V> newInvokeContext() {
        return new SpringCacheInvokeContext<>(applicationContext);
    }
}
