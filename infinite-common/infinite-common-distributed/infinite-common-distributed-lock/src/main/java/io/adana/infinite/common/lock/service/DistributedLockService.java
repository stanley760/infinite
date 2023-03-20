package io.adana.infinite.common.lock.service;

/**
 * @author sakura
 * @description logic interface class that call the implementation of related.
 * @date 2023/3/15 16:07
 */
public interface DistributedLockService<T> {

    /**
     * the function of acquire the special lock.
     *
     * @param key the key
     * @param value  the value
     * @param expireTime expiration date.
     * @param acquireLockTimeout the max time that allow to acquire the lock.
     * @return {@link java.lang.Object}
     */
    T acquire(String key,String value, long expireTime, long acquireLockTimeout);

    /**
     * the function of release the special lock.
     *
     * @param lockKey the key.
     * @param value  the value
     * @param instance the lock instance.
     * @return {@link java.lang.Boolean}
     */
    Boolean release(String lockKey, String value, T instance);
}
