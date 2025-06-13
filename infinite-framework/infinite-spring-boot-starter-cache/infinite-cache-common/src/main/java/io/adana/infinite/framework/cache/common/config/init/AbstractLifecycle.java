package io.adana.infinite.framework.cache.common.config.init;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;

import java.util.concurrent.locks.ReentrantLock;

/**
 * @author stanley
 * @description: todo
 * @datetime 2025-06-13 17:35
 * @version: 1.0
 */
@Slf4j
public abstract class AbstractLifecycle implements InitializingBean, DisposableBean {

    private volatile boolean initialized = false;
    private volatile boolean destroyed = false;
    private final ReentrantLock lifecycleLock = new ReentrantLock();

    @Override
    public final void afterPropertiesSet() throws Exception {
        init();
    }

    @Override
    public final void destroy() throws Exception {
        shutdown();
    }

    public final void init() {
        lifecycleLock.lock();
        try {
            if (destroyed) {
                throw new IllegalStateException("Cannot initialize after destruction");
            }
            if (!initialized) {
                try {
                    // notifyListeners(LifecycleEvent.BEFORE_INIT);
                    doInit();
                    initialized = true;
                    // notifyListeners(LifecycleEvent.AFTER_INIT);
                    log.info("Component {} initialized successfully", getClass().getSimpleName());
                } catch (Exception e) {
                    // notifyListeners(LifecycleEvent.INIT_FAILED);
                    throw new RuntimeException("Initialization failed for " + getClass().getSimpleName(), e);
                }
            }
        } finally {
            lifecycleLock.unlock();
        }
    }

    public final void shutdown() {
        lifecycleLock.lock();
        try {
            if (initialized && !destroyed) {
                try {
                    // notifyListeners(LifecycleEvent.BEFORE_SHUTDOWN);
                    doShutdown();
                    destroyed = true;
                    initialized = false;
                    // notifyListeners(LifecycleEvent.AFTER_SHUTDOWN);
                    log.info("Component {} shutdown successfully", getClass().getSimpleName());
                } catch (Exception e) {
                    // notifyListeners(LifecycleEvent.SHUTDOWN_FAILED);
                    log.error("Shutdown failed for " + getClass().getSimpleName(), e);
                    destroyed = true;
                    initialized = false;
                }
            }
        } finally {
            lifecycleLock.unlock();
        }
    }

    protected abstract void doInit() throws Exception;

    protected abstract void doShutdown() throws Exception;

//    @EventListener
//    public void handleContextRefreshedEvent(ContextRefreshedEvent event) {
//        // 在Spring上下文刷新后执行额外的初始化逻辑
//        onContextRefreshed();
//    }
//
//    protected void onContextRefreshed() {
//        // 子类可以重写此方法
//    }

}