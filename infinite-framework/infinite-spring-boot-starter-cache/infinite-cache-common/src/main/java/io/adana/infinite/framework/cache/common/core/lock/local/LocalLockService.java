package io.adana.infinite.framework.cache.common.core.lock.local;

import io.adana.infinite.framework.cache.common.core.lock.AutoReleaseLock;
import io.adana.infinite.framework.cache.common.core.lock.LockService;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-12 16:50
 * @version: 1.0
 */
public class LocalLockService<K> implements LockService<K> {

    private final Map<K, LocalLock> locks;

    public LocalLockService(int capacity) {
        this.locks = new ConcurrentHashMap<>((int) Math.ceil((double) capacity / 0.75));
    }
    // TODO complement the logical code.
    @Override
    public AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit) {
        LocalLock lock = locks.computeIfAbsent(key, k -> new LocalLock());
        try {
            if (lock.tryLock(expire, timeUnit)) {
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
        return null;
    }
}
