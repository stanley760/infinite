package io.adana.infinite.framework.cache.core.cache;

import io.adana.infinite.framework.cache.core.decorator.AbstractCacheDecorator;
import io.adana.infinite.framework.cache.core.enums.RefreshPolicy;

import java.util.Map;
import java.util.Set;

/**
 * @author stanley
 * @description: 异步编排实现缓存刷新 TODO
 * @datetime 2025-05-22 11:25
 * @version: 1.0
 */
public class RefreshCache<K, V> extends AbstractCacheDecorator<K, V> {

    public static final byte[] LOCK_KEY_SUFFIX = "_#RL#".getBytes();
    public static final byte[] TIMESTAMP_KEY_SUFFIX = "_#TS#".getBytes();

    protected CacheConfig<K, V> config;

    public RefreshCache(Cache<K, V> cache) {
        super(cache);
        this.config = config();
    }

    @Override
    public V get(K key) {
        if (config.getRefreshPolicy() != null && config.getLoader() != null) {
            createUpdateRefreshTask(key);
        }
        return super.get(key);
    }

    @Override
    public Map<K, V> getAll(Set<? extends K> keys) {
        return super.getAll(keys);
    }

    public void createUpdateRefreshTask(K key) {
        RefreshPolicy refreshPolicy = config.getRefreshPolicy();
        if (refreshPolicy == null) {
            return;
        }
        long refreshTime = refreshPolicy.getRefreshTime();
    }
}
