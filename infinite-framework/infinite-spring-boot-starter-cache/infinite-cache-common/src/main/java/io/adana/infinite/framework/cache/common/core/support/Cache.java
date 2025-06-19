package io.adana.infinite.framework.cache.common.core.support;

import io.adana.infinite.framework.cache.common.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheRespCode;
import io.adana.infinite.framework.cache.common.core.domain.response.MultiGetResp;
import io.adana.infinite.framework.cache.common.core.lock.AutoReleaseLock;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;

import java.io.Closeable;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @date 2025/4/25
 */
public interface Cache<K, V> extends Closeable {

    /**
     * 获取缓存
     */
    default V get(K key) {
        CacheGetResp<V> result = getWrapper(key);
        if (result.isSuccess()) {
            return result.getValue();
        } else {
            return null;
        }
    }

    default Map<K, V> getAll(Set<? extends K> keys) {
        MultiGetResp<K, V> cacheGetResults = getAllWrapper(keys);
        return cacheGetResults.unwrapValues();
    }

    default void put(K key, V value) {
        putWrapper(key, value);
    }

    default void put(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        putWrapper(key, value, expireAfterWrite, timeUnit);
    }

    default void putAll(Map<? extends K, ? extends V> map) {
        putAllWrapper(map);
    }

    default boolean putIfAbsent(K key, V value) {
        CacheResp resp = putIfAbsentWrapper(key, value, config().getExpireAfterWriteIn(), TimeUnit.MILLISECONDS);
        return resp.getResultCode() == CacheRespCode.SUCCESS;
    }


    default void putAll(Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        putAllWrapper(map, expireAfterWrite, timeUnit);
    }

    default boolean evict(K key) {
        return evictWrapper(key).isSuccess();
    }

    default void evictAll(Set<? extends K> keys) {
        evictAllWrapper(keys);
    }

    /**
     * 检查缓存是否存在
     * @param key key
     * @return true:存在 false:不存在
     */
    default boolean exists(K key) {
        return get(key) != null;
    }


    CacheGetResp<V> getWrapper(K key);

    MultiGetResp<K, V> getAllWrapper(Set<? extends K> keys);

    default V computeIfAbsent(K key, Function<K, V> loader) {
        return computeIfAbsent(key, loader, config().isCacheNullValue());
    }

    /**
     * Computes a value associated with the specified key and stores the result in this cache.
     * @param  key the key
     * @param loader the value loader
     * @param cacheNullValue true if null value returned by loader should put into cache use the key
     * @return the value associated with the key, or null if there is no mapping for the key and the loader returned null.
     */
    V computeIfAbsent(K key, Function<K, V> loader, boolean cacheNullValue);

    V computeIfAbsent(K key, Function<K, V> loader, boolean cacheNullValue, long expireAfterWrite, TimeUnit timeUnit);

    default CacheResp putWrapper(K key, V value) {
        if (key == null) {
            return CacheResp.FAIL_ILLEGAL_ARGUMENT;
        }
        return putWrapper(key, value, config().getExpireAfterWriteIn(), TimeUnit.MILLISECONDS);
    }

    CacheResp putWrapper(K key, V value, long expireAfterWrite, TimeUnit timeUnit);

    default CacheResp putAllWrapper(Map<? extends K, ? extends V> map) {
        if (map == null) {
            return CacheResp.FAIL_ILLEGAL_ARGUMENT;
        }
        return putAllWrapper(map, config().getExpireAfterWriteIn(), TimeUnit.MILLISECONDS);
    }

    CacheResp putAllWrapper(Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit);


    /**
     * remove the key with value from cache if it exists, otherwise do nothing.
     * @param key key which will be removed from cache
     * @return the response
     */
    CacheResp evictWrapper(K key);


    CacheResp evictAllWrapper(Set<? extends K> keys);

    CacheResp putIfAbsentWrapper(K key, V value, long expireAfterWrite, TimeUnit timeUnit);

    <T> T unwrap(Class<T> clazz);

    @Override
    default void close() {
    }

    CacheConfig<K, V> config();

    default AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit) {
        throw new UnsupportedOperationException("Lock not supported");
    }

    default boolean tryLockAndRun(K key, long expire, TimeUnit timeUnit, Runnable action){
        try (AutoReleaseLock lock = tryLock(key, expire, timeUnit)) {
            if (lock != null) {
                action.run();
                return true;
            } else {
                return false;
            }
        }
    }
}
