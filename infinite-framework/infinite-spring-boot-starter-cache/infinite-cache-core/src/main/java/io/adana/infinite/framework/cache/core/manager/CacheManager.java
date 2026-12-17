package io.adana.infinite.framework.cache.core.manager;

import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import java.util.Map;

/**
 * @author stanley
 */
public interface CacheManager<K, V> {

    Cache<K, V> getCache(String group, String cacheName);

    /**
     * 返回所有缓存实例的只读快照：group -&gt; (cacheName -&gt; Cache)。
     *
     * <p>供管理端枚举实例使用，返回的是不可变拷贝，修改不会影响管理器内部状态。
     */
    Map<String, Map<String, Cache<K, V>>> getAllCaches();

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
