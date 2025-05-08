package io.adana.infinite.framework.cache.core.cache;

import java.io.Closeable;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public interface Cache<K, V> extends Closeable {

    /**
     * 获取缓存
     */
    V get(K key);

    /**
     * 获取缓存，如果不存在则使用supplier加载并缓存
     */
    Map<K, V> getAll(Set<? extends K> keys);

    /**
     * 异步获取缓存
     */
    CompletableFuture<V> getAsync(K key);

    /**
     * 异步获取缓存，如果不存在则使用supplier加载并缓存
     */
    CompletableFuture<V> getAsync(K key, Supplier<V> supplier);

    /**
     * 设置缓存
     */
    void put(K key, V value);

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

    /**
     * 获取缓存名称
     */
    String getName();
}
