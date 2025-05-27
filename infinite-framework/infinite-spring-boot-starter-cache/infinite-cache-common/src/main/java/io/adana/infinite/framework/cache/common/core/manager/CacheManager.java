package io.adana.infinite.framework.cache.common.core.manager;

import io.adana.infinite.framework.cache.common.core.cache.Cache;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.common.core.template.QuickJavaConfig;

/**
 * @author stanley
 */
public interface CacheManager {

    <K, V> Cache<K, V> getCache(String area, String cacheName);

    <K, V> void putCache(String area, String cacheName, Cache<K, V> cache);

    BroadcastManager getBroadcastManager(String groupName);

    void putBroadcastManager(String area, BroadcastManager broadcastManager);

    default <K, V> Cache<K, V> getCache(String cacheName) {
        return getCache(CacheConstant.DEFAULT_GROUP, cacheName);
    }

    default <K, V> void putCache(String cacheName, Cache<K, V> cache){
        putCache(CacheConstant.DEFAULT_GROUP, cacheName, cache);
    }

    /**
     * create or get Cache instance.
     * @see QuickJavaConfig#newBuilder(String)
     */
    <K, V> Cache<K, V> getOrCreateCache(QuickJavaConfig config);

    default void putBroadcastManager(BroadcastManager broadcastManager){
        putBroadcastManager(CacheConstant.DEFAULT_GROUP, broadcastManager);
    }

}
