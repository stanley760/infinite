package io.adana.infinite.framework.cache.common.core.lock.local;

import io.adana.infinite.framework.cache.common.core.lock.LockService;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-12 16:50
 * @version: 1.0
 */
public class LocalLockService implements LockService {

    private final Map<String, LocalLock> locks;

    public LocalLockService(int capacity) {
        this.locks = new ConcurrentHashMap<>((int) Math.ceil((double) capacity / 0.75));
    }

    @Override
    public Lock acquireLock(String name) {
        return locks.compute(name, (na, lock) -> {
            if (lock == null) {
                return new LocalLock();
            }
            lock.increment();
            return lock;
        });
    }

    @Override
    public void release(String name) {
        locks.computeIfPresent(name, (na, lock) -> {
            if (lock.decrementAndGet() <= 0) {
                return null;
            }
            return lock;
        });
    }

    @Override
    public int size() {
        return locks.size();
    }
}
