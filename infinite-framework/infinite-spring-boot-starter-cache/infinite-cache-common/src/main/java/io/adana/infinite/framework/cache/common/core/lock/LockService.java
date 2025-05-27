package io.adana.infinite.framework.cache.common.core.lock;

import java.util.concurrent.locks.Lock;

public interface LockService {

    Lock acquireLock(String name);

    void release(String name);

    int size();
}
