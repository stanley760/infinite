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
    private final LifecycleHandler handler;
    @Getter
    private boolean initialized;
    @Getter
    private boolean shutdown;

    public LifecycleManager(LifecycleHandler handler) {
        this.handler = handler;
    }

    public void init() {
        lock.lock();
        try {
            if (!initialized) {
                handler.onInit();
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
                handler.onShutdown();
                initialized = false;
                shutdown = true;
            }
        } finally {
            lock.unlock();
        }
    }

}
