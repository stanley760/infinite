package io.adana.infinite.framework.cache.core.cache;

import io.adana.infinite.framework.cache.core.decorator.AbstractCacheDecorator;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-21 14:08
 * @version: 1.0
 */
public class SimpleProxyCache<K, V> extends AbstractCacheDecorator<K, V> {

    public SimpleProxyCache(Cache<K, V> cache) {
        super(cache);
    }

    @Override
    public V get(K key) {
        return targetCache.get(key);
    }

    @Override
    public Map<K, V> get(Set<? extends K> keys) {
        return targetCache.get(keys);
    }

    @Override
    public CompletableFuture<V> getAsync(K key) {
        return null;
    }

    @Override
    public CompletableFuture<V> getAsync(K key, Supplier<V> supplier) {
        return null;
    }

    @Override
    public CompletableFuture<Map<K, V>> getAllAsync(Set<? extends K> keys) {
        return null;
    }

    @Override
    public void put(K key, V value, long ttl, TimeUnit unit) {

    }

    @Override
    public CompletableFuture<Void> putAsync(K key, V value) {
        return null;
    }

    @Override
    public CompletableFuture<Void> putAsync(K key, V value, long ttl, TimeUnit unit) {
        return null;
    }

    @Override
    public CompletableFuture<Void> putAllAsync(Map<? extends K, ? extends V> map) {
        return null;
    }

    @Override
    public Collection<K> keys() {
        return List.of();
    }

    @Override
    public void evict(K key) {

    }

    @Override
    public CompletableFuture<Void> evictAsync(K key) {
        return null;
    }

    @Override
    public void clear() {

    }

    @Override
    public CompletableFuture<Void> clearAsync() {
        return null;
    }

    @Override
    public void close() throws IOException {
        targetCache.close();
    }
}
