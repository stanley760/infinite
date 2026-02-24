package io.adana.infinite.framework.cache.common.config.lifecycle;

import lombok.Getter;

import java.util.concurrent.locks.ReentrantLock;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/14 13:39
 **/
public class LifecycleManager {
    private final ReentrantLock lock = new ReentrantLock();

    private final Runnable initAction;

    private final Runnable shutdownAction;

    @Getter
    private boolean initialized;
    @Getter
    private boolean shutdown;

    public LifecycleManager(Runnable initAction, Runnable shutdownAction) {
        this.initAction = initAction != null ? initAction : () -> {};
        this.shutdownAction = shutdownAction != null ? shutdownAction : () -> {};
    }

    public void init() {
        lock.lock();
        try {
            if (!initialized) {
                initAction.run();
                initialized = true;
            }
        } finally {
            lock.unlock();
        }
    }

    public void shutdown() {
        lock.lock();
        try {
            if (initialized && !shutdown) {
                shutdownAction.run();
                initialized = false;
                shutdown = true;
            }
        } finally {
            lock.unlock();
        }
    }

}
