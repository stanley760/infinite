package io.adana.infinite.common.lock.factory;

import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.lock.domain.DistributedLockProperties;
import io.adana.infinite.common.lock.domain.po.DistributedLockInfo;
import io.adana.infinite.common.lock.exception.DistributedLockException;
import io.adana.infinite.common.lock.service.DistributedLockService;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author sakura
 * @description: create an entress to call
 * @datetime 2023-03-27 16:37
 * @version: 1.0
 */
@Slf4j
public class DistributedLockFactory implements InitializingBean {

    //
    private static final ConcurrentHashMap<Class<? extends DistributedLockService<?>>, DistributedLockService<?>> serviceCache = new ConcurrentHashMap<>();

    @Setter
    private DistributedLockProperties lockProperties;

    @Setter
    private List<DistributedLockService<?>> lockServices;

    /**
     * acquire the special lock.
     *
     * @param key the key of the lock.
     * @param value the value of the lock.
     * @param expireTime expiration date.
     * @param acquireLockTimeout the max time of allow acquiring to get the lock.
     * @param lockServices one or many lock implementations
     * @return {@link DistributedLockInfo}
     */
    public DistributedLockInfo acquire(String key, String value, long expireTime, long acquireLockTimeout, Class<? extends DistributedLockService> lockServices) {
        // todo
        return null;
    }

    /**
     * unlock the special lock.
     *
     * @param lock the entity of lock.
     * @return {@link java.lang.Boolean}
     */
    public Boolean release(DistributedLockInfo lock) {
        // todo
        return false;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        //check some parameteres of the setting's file
        checkConfigItems();
    }

    /**
     *
     */
    private void checkConfigItems() {
        Asserts.isFalse(Objects.isNull(lockProperties)).throwException(DistributedLockException.PROPERITIES_NOT_BE_NULL);
        Asserts.isFalse(lockProperties.getAcquireLockTimeout() < 0).throwException(DistributedLockException.ACQUIRE_TIMEOUT_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(lockProperties.getExpire() < -1).throwException(DistributedLockException.EXPIRE_MUST_BE_LARGE_THAN_MINUS_TWO);
        Asserts.isFalse(lockProperties.getRetryTimes() < 0).throwException(DistributedLockException.RETRY_TIMES_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(lockProperties.getRetryIntervalTimeout() < 0).throwException(DistributedLockException.RETRY_TIMEOUT_NOT_BE_LEAST_ZERO);
    }
}
