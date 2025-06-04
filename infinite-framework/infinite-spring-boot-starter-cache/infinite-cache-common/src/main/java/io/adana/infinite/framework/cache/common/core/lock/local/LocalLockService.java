package io.adana.infinite.framework.cache.common.core.lock.local;

import io.adana.infinite.framework.cache.common.core.cache.CacheConfig;
import io.adana.infinite.framework.cache.common.core.lock.AutoReleaseLock;
import io.adana.infinite.framework.cache.common.core.lock.LockService;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-12 16:50
 * @version: 1.0
 */
@Slf4j
public class LocalLockService<K> implements LockService<K> {

    private final Map<K, LocalLock> locks;

    private final CacheConfig<K, ?> config;

    public LocalLockService(int capacity, CacheConfig<K, ?> config) {
        this.locks = new ConcurrentHashMap<>((int) Math.ceil((double) capacity / 0.75));
        this.config = config;
    }

    @Override
    public AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit) {
        if (key == null) {
            return null;
        }
        cleanExpiredLocks();

        final String uid = UUID.randomUUID().toString();
        final long expireTimestamp = System.currentTimeMillis() + timeUnit.toMillis(expire);

        int lockCount = 0;
        while (lockCount++ < config.getLockCount()) {
            LocalLock lock = locks.computeIfAbsent(key, k -> new LocalLock(uid, expireTimestamp));
            try {
                if (lock.tryLock(expire, timeUnit)) {
                    if (lock.isExpired()) {
                        locks.remove(key);
                        log.info("[Local lock] [{} of {}] [{}] lock expired during acquisition, key = {}",
                                lockCount, config.getLockCount(), uid, key);
                        continue;
                    }
                    if (uid.equals(lock.getLockId())) {
                        log.info("[local lock] [{} of {}] [{}] successfully get a lock, key = {}", lockCount, config.getLockCount(), uid, key);
                        return new LocalAutoReleaseLock(key, lock, uid);
                    }

                    return () -> {

                        lock.unlock();
                        if (lock.decrementAndGet() == 0) {
                            locks.remove(key);
                        }
                    };
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return null;
    }

    @Override
    public void cleanExpiredLocks() {
        locks.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }


    private class LocalAutoReleaseLock implements AutoReleaseLock {
        private final K key;
        private final LocalLock lock;
        private final String lockId;
        private final CacheConfig config;

        public LocalAutoReleaseLock(K key, LocalLock lock, String lockId) {
            this.key = key;
            this.lock = lock;
            this.lockId = lockId;
            this.config = LocalLockService.this.config;
        }

        @Override
        public void close() {
            
        }
    }
}
