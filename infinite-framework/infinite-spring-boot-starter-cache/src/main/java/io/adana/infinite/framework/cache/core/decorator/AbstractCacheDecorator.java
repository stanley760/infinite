package io.adana.infinite.framework.cache.core.decorator;

import io.adana.infinite.framework.cache.core.cache.Cache;
import io.adana.infinite.framework.cache.core.cache.CacheConfig;
import io.adana.infinite.framework.cache.core.cache.ProxyCache;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-21 11:54
 * @version: 1.0
 */
public abstract class AbstractCacheDecorator<K, V> implements ProxyCache<K, V> {

    protected Cache<K, V> targetCache;

    public AbstractCacheDecorator(Cache<K, V> cache) {
        this.targetCache = cache;
    }

    @Override
    public Cache<K, V> getTargetCache() {
        return targetCache;
    }

    @Override
    public CacheConfig<K, V> config() {
        return targetCache.config();
    }
}
