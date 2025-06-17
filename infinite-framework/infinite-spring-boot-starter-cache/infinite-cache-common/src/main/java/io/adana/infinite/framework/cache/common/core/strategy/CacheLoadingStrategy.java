package io.adana.infinite.framework.cache.common.core.strategy;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.function.CacheLoader;

import java.util.Map;
import java.util.Set;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 16:25
 * @version: 1.0
 */
public interface CacheLoadingStrategy<K, V> {

    V loadValue(K key, CacheLoader<K, V> loader, Cache<K, V> cache);

    Map<K, V> loadValues(Set<? extends K> keys, CacheLoader<K, V> loader, Cache<K, V> cache);

    default boolean needUpdate(V loadedValue, CacheLoader<K, V> loader, Cache<K, V> cache) {
        if (loadedValue == null && !cache.config().isCacheNullValue()) {
            return false;
        }
        return !loader.banCacheUpdate();
    }
}
