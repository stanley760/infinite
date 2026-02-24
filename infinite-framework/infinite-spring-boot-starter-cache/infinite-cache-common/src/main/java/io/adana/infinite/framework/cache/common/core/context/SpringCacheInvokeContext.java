package io.adana.infinite.framework.cache.common.core.context;

import org.springframework.context.ApplicationContext;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-18 17:47
 * @version: 1.0
 */
public class SpringCacheInvokeContext<K, V> extends CacheInvokeContext<K, V> {

    protected ApplicationContext context;

    public SpringCacheInvokeContext(ApplicationContext context) {
        this.context = context;
    }

    public Object bean(String name) {
        return context.getBean(name);
    }
}
