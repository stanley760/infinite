package io.adana.infinite.framework.cache.core.manager;

import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;

/**
 * @author stanley
 */
public interface CacheManager<K, V> {

    Cache<K, V> getCache(String group, String cacheName);

    void putCache(String group, String cacheName, Cache<K, V> cache);

    BroadcastManager<K, V> getBroadcastManager(String groupName);

    void putBroadcastManager(String group, BroadcastManager<K, V> broadcastManager);

    default Cache<K, V> getCache(String cacheName) {
        return getCache(CacheConstant.DEFAULT_GROUP, cacheName);
    }

    default void putCache(String cacheName, Cache<K, V> cache) {
        putCache(CacheConstant.DEFAULT_GROUP, cacheName, cache);
    }

    /**
     * create or get Cache instance.
     *
     * @see QuickJavaConfig#newBuilder(String, String)
     */
    Cache<K, V> getOrCreateCache(QuickJavaConfig config);

    default void putBroadcastManager(BroadcastManager<K, V> broadcastManager) {
        putBroadcastManager(CacheConstant.DEFAULT_GROUP, broadcastManager);
    }
}
