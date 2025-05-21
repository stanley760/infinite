package io.adana.infinite.framework.cache.core.cache;

import io.adana.infinite.framework.cache.core.exception.CacheInvokeException;

import javax.cache.CacheException;
import java.io.Closeable;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * @author stanley
 * @date 2025/4/25
 */
public interface Cache<K, V> extends Closeable {

    /**
     * 获取缓存
     */
    default V get(K key) {
        try {
            return getAsync(key).get();
        } catch (InterruptedException | ExecutionException e) {
            return null;
        }
    }

    /**
     * 检查缓存是否存在
     * @param key key
     * @return true:存在 false:不存在
     */
    default boolean exists(K key) {
        return get(key) != null;
    }

    /**
     * 获取缓存
     */
    default Map<K, V> get(Set<? extends K> keys) {
        try {
            return getAllAsync(keys).get();
        } catch (InterruptedException | ExecutionException e) {
            return Collections.emptyMap();
        }
    }

    /**
     * 异步获取缓存
     */
    CompletableFuture<V> getAsync(K key);

    /**
     * 异步获取缓存，如果不存在则使用supplier加载并缓存
     */
    CompletableFuture<V> getAsync(K key, Supplier<V> supplier);

    /**
     * 异步批量获取缓存
     * @param keys key集合
     * @return key-value map
     */
    CompletableFuture<Map<K, V>> getAllAsync(Set<? extends K> keys);


    /**
     * 设置缓存
     */
    default void put(K key, V value) {
        putAsync(key, value);
    }

    /**
     * 批量插入数据
     * @param map  键值对
     */
    default void put(Map<? extends K, ? extends V> map) {
        putAllAsync(map);
    }

    /**
     * 设置缓存并指定过期时间
     */
    void put(K key, V value, long ttl, TimeUnit unit);

    /**
     * 异步设置缓存
     */
    CompletableFuture<Void> putAsync(K key, V value);

    /**
     * 异步设置缓存并指定过期时间
     */
    CompletableFuture<Void> putAsync(K key, V value, long ttl, TimeUnit unit);

    CompletableFuture<Void> putAllAsync(Map<? extends K, ? extends V> map);
    /**
     * 获取所有缓存的key
     * @return key集合
     */
    Collection<K> keys();

    /**
     * 删除缓存
     */
    void evict(K key);

    /**
     * 异步删除缓存
     */
    CompletableFuture<Void> evictAsync(K key);

    /**
     * 清空缓存
     */
    void clear();

    /**
     * 异步清空缓存
     */
    CompletableFuture<Void> clearAsync();


    <T> T unwrap(Class<T> clazz);


    CacheConfig<K, V> config();
}
