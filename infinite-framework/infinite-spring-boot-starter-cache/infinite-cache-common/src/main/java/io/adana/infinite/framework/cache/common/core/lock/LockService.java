package io.adana.infinite.framework.cache.common.core.lock;

import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * TODO!
 */
public interface LockService<K> {

    AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit);

    void cleanExpiredLocks();
}
