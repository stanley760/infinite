package io.adana.infinite.framework.cache.redisson.lock;

import io.adana.infinite.framework.cache.common.core.lock.AutoReleaseLock;
import io.adana.infinite.framework.cache.common.core.lock.remote.RemoteLock;
import org.redisson.api.RLock;

import java.util.concurrent.TimeUnit;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-26 10:17
 * @version: 1.0
 */
public class RedissionLock<K, V> extends RedissonCache<K, V> implements RemoteLock {

    public RedissonLockCache(RedissonCacheConfig<K, V> config) {
        super(config);
    }

    @Override
    public AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit) {
        if (key == null) {
            return null;
        }

        String cacheKey = getCacheKey(key);
        RLock lock = getRedissonClient().getLock(cacheKey);

        try {
            boolean locked = lock.tryLock(0, expire, timeUnit);
            if (locked) {
                return () -> lock.unlock();
            } else {
                return null;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }
}
