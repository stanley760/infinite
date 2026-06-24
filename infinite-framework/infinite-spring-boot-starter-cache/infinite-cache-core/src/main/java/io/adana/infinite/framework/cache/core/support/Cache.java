package io.adana.infinite.framework.cache.core.support;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheRespCode;
import io.adana.infinite.framework.cache.core.domain.response.MultiGetResp;
import io.adana.infinite.framework.cache.core.lock.AutoReleaseLock;
import java.io.Closeable;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author stanley
 * @date 2025/4/25
 */
public interface Cache<K, V> extends Closeable {
    Logger log = LoggerFactory.getLogger(Cache.class);

    /** 获取缓存 */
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
        CacheResp resp =
                putIfAbsentWrapper(
                        key, value, config().getExpireAfterWriteIn(), TimeUnit.MILLISECONDS);
        return resp.getResultCode() == CacheRespCode.SUCCESS;
    }

    default boolean putIfAbsent(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        CacheResp resp = putIfAbsentWrapper(key, value, expireAfterWrite, timeUnit);
        return resp.getResultCode() == CacheRespCode.SUCCESS;
    }

    default void putAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        putAllWrapper(map, expireAfterWrite, timeUnit);
    }

    default boolean evict(K key) {
        return evictWrapper(key).isSuccess();
    }

    default void evictAll(Set<? extends K> keys) {
        evictAllWrapper(keys);
    }

    CacheGetResp<V> getWrapper(K key);

    MultiGetResp<K, V> getAllWrapper(Set<? extends K> keys);

    default V computeIfAbsent(K key, Function<K, V> loader) {
        return computeIfAbsent(key, loader, config().isCacheNullValue());
    }

    /**
     * Computes a value associated with the specified key and stores the result in this cache.
     *
     * @param key the key
     * @param loader the value loader
     * @param cacheNullValue true if null value returned by loader should put into cache use the key
     * @return the value associated with the key, or null if there is no mapping for the key and the
     *     loader returned null.
     */
    V computeIfAbsent(K key, Function<K, V> loader, boolean cacheNullValue);

    V computeIfAbsent(
            K key,
            Function<K, V> loader,
            boolean cacheNullValue,
            long expireAfterWrite,
            TimeUnit timeUnit);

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

    CacheResp putAllWrapper(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit);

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
     * @param key 键
     * @param args 参数
     * @return 执行结果，如果实现不支持则返回 null
     */
    default Object evalLuaScript(String script, K key, Object... args) {
        log.debug("[evalLuaScript] Lua script not supported by default implementation");
        return null;
    }

    @Override
    default void close() {}

    CacheConfig<K, V> config();

    /** Lua 脚本：如果 get(key) == uuid 则 del(key)，否则返回 0 保证只有锁的持有者才能释放锁，防止误删 */
    String LOCK_RELEASE_LUA =
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

    /** 检查锁是否已过期 */
    private boolean isLockExpired(long expireTimestamp) {
        return System.currentTimeMillis() >= expireTimestamp;
    }

    /** 带重试的 backoff 休眠 */
    private static boolean backoffSleep(long backoffTimeMs, int currentCount, int maxCount) {
        if (currentCount < maxCount) {
            try {
                Thread.sleep(backoffTimeMs);
                return false;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return true;
    }

    /**
     * 执行带重试的调查机制，确认是否实际加锁成功
     *
     * @return true 表示实际已加锁成功，false 表示加锁失败
     */
    private boolean inquireLockStatus(
            Cache<K, V> cache, K key, String uuid, CacheConfig<K, V> config) {
        int inquiryCount = 0;
        while (inquiryCount++ < config.getTryLockInquiryCount()) {
            CacheGetResp<V> inquiryResult = cache.getWrapper(key);
            if (inquiryResult.isSuccess()) {
                if (uuid.equals(inquiryResult.getValue())) {
                    log.debug("[tryLock] inquiry succeeded - lock actually obtained. Key={}", key);
                    return true;
                } else {
                    log.debug("[tryLock] inquiry succeeded - not the owner. Key={}", key);
                    return false;
                }
            }
            log.info(
                    "[tryLock] inquiry failed [{}/{}]: Key={}, msg={}",
                    inquiryCount,
                    config.getTryLockInquiryCount(),
                    key,
                    inquiryResult.getMessage());

            // 调查重试前 backoff
            if (backoffSleep(
                    config.getTryLockBackoffTime(),
                    inquiryCount,
                    config.getTryLockInquiryCount())) {
                return false;
            }
        }
        return false;
    }

    /**
     * 执行加锁操作（带重试和调查机制）
     *
     * @return lock 对象，失败返回 null
     */
    @SuppressWarnings("unchecked")
    default AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit) {
        if (key == null) {
            return null;
        }

        final String uuid = UUID.randomUUID().toString();
        final CacheConfig<K, V> config = config();
        final Cache<K, V> cache = this;
        final long expireTimestamp = System.currentTimeMillis() + timeUnit.toMillis(expire);

        // 释放锁逻辑（带重试）
        AutoReleaseLock lock =
                () -> {
                    int unlockCount = 0;
                    while (unlockCount++ < config.getTryLockUnlockCount()) {
                        if (isLockExpired(expireTimestamp)) {
                            log.info("[tryLock] unlock skipped - lock expired. Key={}", key);
                            return;
                        }

                        // 尝试 Lua 脚本释放
                        Object luaResult = cache.evalLuaScript(LOCK_RELEASE_LUA, key, uuid);
                        if (luaResult instanceof Number && ((Number) luaResult).longValue() == 1) {
                            log.debug(
                                    "[tryLock] unlock succeeded with Lua [{}/{}]. Key={}",
                                    unlockCount,
                                    config.getTryLockUnlockCount(),
                                    key);
                            return;
                        }
                        if (luaResult instanceof Number && ((Number) luaResult).longValue() == 0) {
                            log.warn("[tryLock] unlock failed - lock value mismatch. Key={}", key);
                            return;
                        }

                        // Lua 不支持，降级到普通删除
                        CacheResp unlockResult = cache.evictWrapper(key);
                        if (unlockResult.isSuccess()) {
                            log.debug(
                                    "[tryLock] unlock succeeded with fallback [{}/{}]. Key={}",
                                    unlockCount,
                                    config.getTryLockUnlockCount(),
                                    key);
                            return;
                        }
                        if (unlockResult.getResultCode() == CacheRespCode.FAIL
                                || unlockResult.getResultCode() == CacheRespCode.PART_SUCCESS) {
                            log.info(
                                    "[tryLock] unlock failed [{}/{}], will retry. Key={}, msg={}",
                                    unlockCount,
                                    config.getTryLockUnlockCount(),
                                    key,
                                    unlockResult.getMessage());
                            continue;
                        }
                        log.warn(
                                "[tryLock] unlock failed with unexpected result. Key={}, result={}",
                                key,
                                unlockResult.getResultCode());
                        return;
                    }
                    log.warn(
                            "[tryLock] unlock failed after {} attempts. Key={}",
                            config.getTryLockUnlockCount(),
                            key);
                };

        // 加锁逻辑
        int lockCount = 0;
        while (lockCount++ < config.getTryLockLockCount()) {
            CacheResp lockResult = cache.putIfAbsentWrapper(key, (V) uuid, expire, timeUnit);

            if (lockResult.isSuccess()) {
                log.debug(
                        "[tryLock] lock obtained [{}/{}]. Key={}",
                        lockCount,
                        config.getTryLockLockCount(),
                        key);
                return lock;
            }

            if (lockResult.getResultCode() == CacheRespCode.EXISTS) {
                log.debug("[tryLock] lock held by others. Key={}", key);
                return null;
            }

            // 网络或异常情况，执行调查机制
            boolean isInquirySuccess =
                    (lockResult.getResultCode() == CacheRespCode.FAIL
                            || lockResult.getResultCode() == CacheRespCode.PART_SUCCESS);
            if (!isInquirySuccess) {
                log.warn(
                        "[tryLock] unexpected lock result. Key={}, result={}",
                        key,
                        lockResult.getResultCode());
                return null;
            }

            log.info(
                    "[tryLock] lock failed, inquiring... Key={}, msg={}",
                    key,
                    lockResult.getMessage());

            // 调查确认实际加锁状态
            if (inquireLockStatus(cache, key, uuid, config)) {
                return lock;
            }

            // 调查失败，backoff 后重试
            if (backoffSleep(
                    config.getTryLockBackoffTime(), lockCount, config.getTryLockLockCount())) {
                return null;
            }
        }

        log.debug(
                "[tryLock] lock failed after {} attempts. Key={}",
                config.getTryLockLockCount(),
                key);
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
