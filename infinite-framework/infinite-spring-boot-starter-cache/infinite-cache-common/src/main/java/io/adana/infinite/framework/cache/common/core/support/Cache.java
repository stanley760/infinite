package io.adana.infinite.framework.cache.common.core.support;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheRespCode;
import io.adana.infinite.framework.cache.common.core.domain.response.MultiGetResp;
import io.adana.infinite.framework.cache.common.core.lock.AutoReleaseLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @date 2025/4/25
 */
public interface Cache<K, V> extends Closeable {
    Logger log = LoggerFactory.getLogger(Cache.class);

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
     *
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
     *
     * @param key            the key
     * @param loader         the value loader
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
     *
     * @param key key which will be removed from cache
     * @return the response
     */
    CacheResp evictWrapper(K key);

    CacheResp evictAllWrapper(Set<? extends K> keys);

    CacheResp putIfAbsentWrapper(K key, V value, long expireAfterWrite, TimeUnit timeUnit);

    <T> T unwrap(Class<T> clazz);

    /**
     * 执行 Lua 脚本（可选操作）
     *
     * @param script Lua 脚本
     * @param key    键
     * @param args   参数
     * @return 执行结果，如果实现不支持则返回 null
     */
    default Object evalLuaScript(String script, K key, Object... args) {
        log.debug("[evalLuaScript] Lua script not supported by default implementation");
        return null;
    }

    @Override
    default void close() {
    }

    CacheConfig<K, V> config();

    @SuppressWarnings("unchecked")
    default AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit) {
        if (key == null) {
            return null;
        }

        // 唯一标识，用于锁归属校验
        final String uuid = UUID.randomUUID().toString();
        final CacheConfig<K, V> config = config();
        final Cache<K, V> cache = this;

        // 1. 加锁逻辑优化：简单的重试机制，去除复杂的“调查”
        int lockCount = 0;
        while (lockCount++ < config.getTryLockLockCount()) {
            // 尝试加锁：原子操作
            CacheResp lockResult = cache.putIfAbsentWrapper(key, (V) uuid, expire, timeUnit);

            if (lockResult.isSuccess()) {
                // 加锁成功，构建锁对象
                log.debug("[tryLock] successfully get a lock. Key={}, UUID={}", key, uuid);

                // 2. 释放逻辑：使用 Lua 脚本保证原子性（如果支持）
                return () -> {
                    // Lua 脚本：如果 get(key) == uuid 则 del(key)，否则返回 0
                    // 这保证了只有锁的持有者才能释放锁，防止误删
                    String script = "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

                    // 尝试使用 Cache 实现的 evalLuaScript 方法
                    Object result = cache.evalLuaScript(script, key, uuid);

                    if (result instanceof Number && ((Number) result).longValue() == 1) {
                        log.debug("[tryLock] successfully release the lock with Lua. Key={}", key);
                    } else if (result == null) {
                        // Lua 脚本不支持，使用降级方案（非原子性）
                        Object currentValue = cache.get(key);
                        if (uuid.equals(currentValue)) {
                            cache.evict(key);
                            log.debug("[tryLock] release lock with fallback method. Key={}", key);
                        } else {
                            log.warn("[tryLock] lock value mismatch, cannot release. Key={}", key);
                        }
                    } else {
                        log.warn("[tryLock] failed to release lock (lock expired or stolen). Key={}", key);
                    }
                };

            } else if (lockResult.getResultCode() == CacheRespCode.EXISTS) {
                // 锁已被他人持有，无需等待直接返回（或者根据业务需求在循环里 sleep 后重试）
                log.debug("[tryLock] others holds the lock, return null. Key={}", key);
                return null;
            } else {
                // FAIL, PART_SUCCESS 等网络或异常情况
                log.info("[tryLock] cache access failed (network issue?), will retry. Key={}, msg={}",
                        key, lockResult.getMessage());

                // 重试前休眠，避免忙等待
                if (lockCount < config.getTryLockLockCount()) {
                    try {
                        Thread.sleep(config.getTryLockBackoffTime());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                }
            }
        }

        log.debug("[tryLock] return null after {} attempts. Key={}", config.getTryLockLockCount(), key);
        return null;
    }

    default boolean tryLockAndRun(K key, long expire, TimeUnit timeUnit, Runnable action) {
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
