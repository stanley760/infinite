package io.adana.infinite.common.lock.factory;

import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.dependencies.exception.ServerException;
import io.adana.infinite.common.dependencies.utils.FunctionUtils;
import io.adana.infinite.common.lock.domain.DistributedLockProperties;
import io.adana.infinite.common.lock.domain.po.DistributedLockInfo;
import io.adana.infinite.common.lock.exception.DistributedLockException;
import io.adana.infinite.common.lock.service.DistributedLockService;
import io.jsonwebtoken.lang.Collections;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.InitializingBean;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author sakura
 * @description: create an entress to call
 * @datetime 2023-03-27 16:37
 * @version: 1.0
 */
@Slf4j
@SuppressWarnings("unchecked")
public class DistributedLockFactory implements InitializingBean {

    private static final ConcurrentHashMap<Class<? extends DistributedLockService>, DistributedLockService<?>> SERVICE_CACHE = new ConcurrentHashMap<>();

    @Setter
    private DistributedLockProperties lockProperties;

    @Setter
    private List<DistributedLockService<?>> lockServices;


    private DistributedLockService<?> currentLockService;
    /**
     * acquire the special lock.
     *
     * @param key the key of the lock.
     * @param value the value of the lock.
     * @param expireTime expiration date.
     * @param acquireLockTimeout the max time of allow acquiring to get the lock.
     * @param serviceParams lock implementations
     * @return {@link DistributedLockInfo}
     */
    public DistributedLockInfo acquire(String key, String value, long expireTime, long acquireLockTimeout, Class<? extends DistributedLockService> serviceParams) {
        expireTime = expireTime < 0 ? lockProperties.getExpire() : expireTime;
        acquireLockTimeout = acquireLockTimeout < 0 ? lockProperties.getAcquireLockTimeout() : acquireLockTimeout;
        AtomicReference<DistributedLockService> lockService = new AtomicReference<>();
        FunctionUtils.run(serviceParams == null).handle(() -> lockService.set(currentLockService), () -> {
            DistributedLockService<?> service = SERVICE_CACHE.get(serviceParams);
            Asserts.isFalse(service == null).throwException(DistributedLockException.LOCK_IMPLEMENTATION_NOT_BE_EMPTY);
            lockService.set(service);
        });
        DistributedLockService currentServiceClass = lockService.get();
        int retryTimes = lockProperties.getRetryTimes();
        long retryIntervalTimeout = lockProperties.getRetryIntervalTimeout();
        CountDownLatch countDownLatch = new CountDownLatch(retryTimes);
        long currentTime = System.currentTimeMillis();
        Object info;
        try {
            do {
                info = currentServiceClass.acquire(key, value, expireTime, acquireLockTimeout);
                countDownLatch.countDown();
                TimeUnit.MILLISECONDS.sleep(retryIntervalTimeout);
            }while (System.currentTimeMillis() - currentTime < acquireLockTimeout);
        } catch (InterruptedException e) {
            log.info("acquiring the lock errors:", e);
            Thread.currentThread().interrupt();
            throw new ServerException("try to acquiring the lock have an error. check and find item stack information.");
        }

        return info != null ? DistributedLockInfo.builder().key(key).value(value).
                expire(expireTime).
                acquireLockTimeout(acquireLockTimeout).
                instance(info).
                lockService(currentServiceClass)
                .build() : null;
    }


    /**
     * unlock the special lock.
     *
     * @param lock the entity of lock.
     * @return {@link java.lang.Boolean}
     */
    public Boolean release(DistributedLockInfo lock) {

        return lock != null && lock.getLockService().release(lock.getKey(), lock.getValue(), lock.getInstance());
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        //check some parameteres of the setting's file
        checkConfigItems();
        lockServices.forEach(lock -> {
            SERVICE_CACHE.put(lock.getClass(), lock);
        });
        Class<? extends DistributedLockService<?>> currentLock = lockProperties.getLockService();
        FunctionUtils.run(Objects.isNull(currentLock)).handle(() -> {
            this.currentLockService = lockServices.get(0);
        }, () -> {
            this.currentLockService = SERVICE_CACHE.get(currentLockService);
            Asserts.isFalse(Objects.isNull(this.currentLockService)).
                    throwException(DistributedLockException.CURRENT_LOCK_IMPLEMENTATION_NOT_BE_EMPTY);
        });
    }

    /**
     * check out the configuration iterms
     */
    private void checkConfigItems() {
        Asserts.isFalse(Objects.isNull(lockProperties)).throwException(DistributedLockException.PROPERITIES_NOT_BE_NULL);
        Asserts.isFalse(lockProperties.getAcquireLockTimeout() < 0).throwException(DistributedLockException.ACQUIRE_TIMEOUT_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(lockProperties.getExpire() < -1).throwException(DistributedLockException.EXPIRE_MUST_BE_LARGE_THAN_MINUS_TWO);
        Asserts.isFalse(lockProperties.getRetryTimes() < 0).throwException(DistributedLockException.RETRY_TIMES_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(lockProperties.getRetryIntervalTimeout() < 0).throwException(DistributedLockException.RETRY_TIMEOUT_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(StringUtils.isBlank(lockProperties.getName())).throwException(DistributedLockException.LOCK_PREFIX_NAME_NOT_BE_NULL);
        Asserts.isFalse(Collections.isEmpty(lockServices)).throwException(DistributedLockException.LOCK_IMPLEMENTATION_NOT_BE_EMPTY);
    }
}
