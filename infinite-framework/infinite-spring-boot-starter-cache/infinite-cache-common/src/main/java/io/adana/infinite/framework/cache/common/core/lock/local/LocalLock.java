package io.adana.infinite.framework.cache.common.core.lock.local;

import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @author stanley
 * @description: jvm local lock
 * @datetime 2025-05-12 16:55
 * @version: 1.0
 */
public class LocalLock implements Lock {

    private final ReentrantLock lock = new ReentrantLock();

    private final AtomicInteger count = new AtomicInteger(1);

    @Getter
    private final String lockId;

    @Getter
    @Setter
    private volatile long expireTime;

    protected LocalLock(String lockId, long expireTime) {
        this.lockId = lockId;
        this.expireTime = expireTime;
    }

    protected int decrementAndGet() {
        return count.decrementAndGet();
    }

    protected void increment() {
        count.incrementAndGet();
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expireTime;
    }

    public void renewalExpireTime(long newExpireTime) {
        this.expireTime = newExpireTime;
    }

    @Override
    public void lock() {
        lock.lock();
    }

    @Override
    public void lockInterruptibly() throws InterruptedException {
        lock.lockInterruptibly();
    }

    @Override
    public boolean tryLock() {
        return lock.tryLock();
    }

    @Override
    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
        return lock.tryLock(time, unit);
    }

    @Override
    public void unlock() {
        lock.unlock();
    }

    @Override
    public Condition newCondition() {
        return lock.newCondition();
    }
}
