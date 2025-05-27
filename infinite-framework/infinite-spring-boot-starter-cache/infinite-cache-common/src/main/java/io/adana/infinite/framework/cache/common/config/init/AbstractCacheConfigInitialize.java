package io.adana.infinite.framework.cache.common.config.init;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.concurrent.locks.ReentrantLock;

/**
 * @author ywb
 * @description:
 * @datetime 2025-04-21 16:10
 * @version: 1.0
 */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractCacheConfigInitialize implements InitializingBean {


    protected final ConfigurableEnvironment environment;

    private final ReentrantLock reentrantLock = new ReentrantLock();

    private volatile boolean initFlag = false;
    @Override
    public void afterPropertiesSet() throws Exception {
        if (!initFlag) {
            reentrantLock.lock();
            try {
                if (!initFlag) {
                    // todo parse configs which belong to local or remote.
                    initFlag = true;
                }
            } finally {
                reentrantLock.unlock();
            }
        }
    }
}
