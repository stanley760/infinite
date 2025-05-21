package io.adana.infinite.framework.cache.core.strategy;

import io.adana.infinite.framework.cache.core.cache.Cache;
import io.adana.infinite.framework.cache.core.event.CacheEvent;
import io.adana.infinite.framework.cache.core.function.CacheLoader;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 16:51
 * @version: 1.0
 */
public class StandardCacheLoadingStrategy<K, V> implements CacheLoadingStrategy<K, V> {

    protected Consumer<CacheEvent<K, V>> eventConsumer;

    public StandardCacheLoadingStrategy(Consumer<CacheEvent<K, V>> eventConsumer) {
        this.eventConsumer = eventConsumer;
    }

    @Override
    public V loadValue(K key, CacheLoader<K, V> loader, Cache<K, V> cache) {
        if (loader != null) {
            // TODO
//            return AbstractCache.computeIfAbsentImpl(key, loader,
//                    cache.config().isCacheNullValue(), 0, null, cache);
            return null;
        } else {
            return cache.get(key);
        }
    }

    @Override
    public Map<K, V> loadValues(Set<? extends K> keys, CacheLoader<K, V> loader, Cache<K, V> cache) {
        return Map.of();
    }

    protected boolean needUpdate(V loadedValue, CacheLoader<K, V> loader, Cache<K, V> cache) {
        if (loadedValue == null && !cache.config().isCacheNullValue()) {
            return false;
        }
        if (loader.banCacheUpdate()) {
            return false;
        }
        return true;
    }
}
