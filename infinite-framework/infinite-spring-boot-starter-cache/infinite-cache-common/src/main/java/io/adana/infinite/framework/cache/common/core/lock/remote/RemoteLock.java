package io.adana.infinite.framework.cache.common.core.lock.remote;

import io.adana.infinite.framework.cache.common.core.lock.AutoReleaseLock;
import org.checkerframework.checker.units.qual.K;

import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 */
public interface RemoteLock {


    AutoReleaseLock tryLock(K key, long expire, TimeUnit timeUnit);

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
