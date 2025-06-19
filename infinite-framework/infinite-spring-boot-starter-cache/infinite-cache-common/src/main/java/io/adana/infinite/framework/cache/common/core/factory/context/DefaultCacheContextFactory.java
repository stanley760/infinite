package io.adana.infinite.framework.cache.common.core.factory.context;

import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-19 9:49
 * @version: 1.0
 */
public class DefaultCacheContextFactory<K, V> implements CacheContextFactory<K, V> {
    @Override
    public CacheInvokeContext<K, V> newInvokeContext() {
        return new CacheInvokeContext<>();
    }
}
