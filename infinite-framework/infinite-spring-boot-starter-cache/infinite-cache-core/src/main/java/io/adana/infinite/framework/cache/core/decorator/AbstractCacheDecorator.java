package io.adana.infinite.framework.cache.core.decorator;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.domain.response.MultiGetResp;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.ProxyCache;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @date 2025-05-21 11:54
 * @version 1.0
 */
public abstract class AbstractCacheDecorator<K, V> implements ProxyCache<K, V> {

    protected final Cache<K, V> delegate;

    public AbstractCacheDecorator(Cache<K, V> delegate) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate cache cannot be null");
        }
        this.delegate = delegate;
    }

    @Override
    public Cache<K, V> getTargetCache() {
        return delegate;
    }

    @Override
    public CacheConfig<K, V> config() {
        return delegate.config();
    }

    @Override
    public V get(K key) {
        return delegate.get(key);
    }

    @Override
    public Map<K, V> getAll(Set<? extends K> keys) {
        return delegate.getAll(keys);
    }

    @Override
    public void put(K key, V value) {
        delegate.put(key, value);
    }

    @Override
    public void putAll(Map<? extends K, ? extends V> map) {
        delegate.putAll(map);
    }

    @Override
    public boolean putIfAbsent(K key, V value) {
        return delegate.putIfAbsent(key, value);
    }

    @Override
    public boolean putIfAbsent(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        return delegate.putIfAbsent(key, value, expireAfterWrite, timeUnit);
    }

    @Override
    public boolean evict(K key) {
        return delegate.evict(key);
    }

    @Override
    public void evictAll(Set<? extends K> keys) {
        delegate.evictAll(keys);
    }

    @Override
    public <T> T unwrap(Class<T> clazz) {
        if (clazz.isAssignableFrom(this.getClass())) {
            return (T) this;
        }
        return delegate.unwrap(clazz);
    }

    @Override
    public CacheGetResp<V> getWrapper(K key) {
        return delegate.getWrapper(key);
    }

    @Override
    public MultiGetResp<K, V> getAllWrapper(Set<? extends K> keys) {
        return delegate.getAllWrapper(keys);
    }

    @Override
    public V computeIfAbsent(K key, Function<K, V> loader) {
        return delegate.computeIfAbsent(key, loader);
    }

    @Override
    public V computeIfAbsent(K key, Function<K, V> loader, boolean cacheNullWhenLoaderReturnNull) {
        return delegate.computeIfAbsent(key, loader, cacheNullWhenLoaderReturnNull);
    }

    @Override
    public V computeIfAbsent(
            K key,
            Function<K, V> loader,
            boolean cacheNullWhenLoaderReturnNull,
            long expireAfterWrite,
            TimeUnit timeUnit) {
        return delegate.computeIfAbsent(
                key, loader, cacheNullWhenLoaderReturnNull, expireAfterWrite, timeUnit);
    }

    @Override
    public void put(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        delegate.put(key, value, expireAfterWrite, timeUnit);
    }

    @Override
    public CacheResp putWrapper(K key, V value) {
        return delegate.putWrapper(key, value);
    }

    @Override
    public CacheResp putWrapper(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        return delegate.putWrapper(key, value, expireAfterWrite, timeUnit);
    }

    @Override
    public void putAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        delegate.putAll(map, expireAfterWrite, timeUnit);
    }

    @Override
    public CacheResp putAllWrapper(Map<? extends K, ? extends V> map) {
        return delegate.putAllWrapper(map);
    }

    @Override
    public CacheResp putAllWrapper(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        return delegate.putAllWrapper(map, expireAfterWrite, timeUnit);
    }

    @Override
    public CacheResp evictWrapper(K key) {
        return delegate.evictWrapper(key);
    }

    @Override
    public CacheResp evictAllWrapper(Set<? extends K> keys) {
        return delegate.evictAllWrapper(keys);
    }

    @Override
    public CacheResp putIfAbsentWrapper(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        return delegate.putIfAbsentWrapper(key, value, expireAfterWrite, timeUnit);
    }

    @Override
    public void close() {
        delegate.close();
    }
}
