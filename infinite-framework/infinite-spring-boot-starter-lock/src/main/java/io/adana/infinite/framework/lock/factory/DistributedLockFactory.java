package io.adana.infinite.framework.lock.factory;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.function.FunctionUtils;
import io.adana.infinite.framework.lock.domain.DistributedLockProperties;
import io.adana.infinite.framework.lock.domain.po.DistributedLockInfo;
import io.adana.infinite.framework.lock.exception.DistributedLockException;
import io.adana.infinite.framework.lock.service.DistributedLockService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.util.CollectionUtils;

/**
 * @author sakura
 * @description: create an entress to call
 * @date 2023-03-27 16:37
 * @version 1.0
 */
@Slf4j
public class DistributedLockFactory implements InitializingBean {

    private static final Map<Class<? extends DistributedLockService<?>>, DistributedLockService<?>>
            SERVICE_CACHE = new ConcurrentHashMap<>();

    @Setter private DistributedLockProperties lockProperties;

    @Setter private List<DistributedLockService<?>> lockServices;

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
    public DistributedLockInfo<?> acquire(
            String key,
            String value,
            long expireTime,
            long acquireLockTimeout,
            Class<? extends DistributedLockService<?>> serviceParams) {
        expireTime = expireTime < 0 ? lockProperties.getExpire() : expireTime;
        acquireLockTimeout =
                acquireLockTimeout < 0
                        ? lockProperties.getAcquireLockTimeout()
                        : acquireLockTimeout;
        AtomicReference<DistributedLockService<?>> lockService = new AtomicReference<>();
        FunctionUtils.run(serviceParams == null)
                .handle(
                        () -> lockService.set(currentLockService),
                        () -> {
                            DistributedLockService<?> service = SERVICE_CACHE.get(serviceParams);
                            Asserts.isFalse(service == null)
                                    .throwException(
                                            DistributedLockException
                                                    .LOCK_IMPLEMENTATION_NOT_BE_EMPTY);
                            lockService.set(service);
                        });
        DistributedLockService<?> currentServiceClass = lockService.get();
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
            } while (System.currentTimeMillis() - currentTime < acquireLockTimeout);
        } catch (Exception e) {
            log.info("acquiring the lock errors:", e);
            Thread.currentThread().interrupt();
            throw new ServerException(
                    "try to acquiring the lock have an error. check and find item stack information.");
        }

        return info != null
                ? DistributedLockInfo.builder()
                        .key(key)
                        .value(value)
                        .expire(expireTime)
                        .acquireLockTimeout(acquireLockTimeout)
                        .instance(info)
                        .lockService(currentServiceClass)
                        .build()
                : null;
    }

    /**
     * unlock the special lock.
     *
     * @param lock the entity of lock.
     * @return {@link java.lang.Boolean}
     */
    public <T> Boolean release(DistributedLockInfo<T> lock) {
        if (lock == null || lock.getLockService() == null) {
            return false;
        }

        @SuppressWarnings("unchecked")
        DistributedLockService<T> service = (DistributedLockService<T>) lock.getLockService();
        return service.release(lock.getKey(), lock.getValue(), lock.getInstance());
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        // check some parameteres of the setting's file
        checkConfigItems();
        lockServices.forEach(
                lock -> {
                    @SuppressWarnings("unchecked")
                    Class<? extends DistributedLockService<?>> lockClass =
                            (Class<? extends DistributedLockService<?>>) lock.getClass();
                    SERVICE_CACHE.put(lockClass, lock);
                });
        Class<? extends DistributedLockService<?>> currentLock = lockProperties.getLockService();
        FunctionUtils.run(Objects.isNull(currentLock))
                .handle(
                        () -> this.currentLockService = lockServices.get(0),
                        () -> {
                            this.currentLockService = SERVICE_CACHE.get(currentLock);
                            Asserts.isFalse(Objects.isNull(this.currentLockService))
                                    .throwException(
                                            DistributedLockException
                                                    .CURRENT_LOCK_IMPLEMENTATION_NOT_BE_EMPTY);
                        });
    }

    /** check out the configuration iterms */
    private void checkConfigItems() {
        Asserts.isFalse(Objects.isNull(lockProperties))
                .throwException(DistributedLockException.PROPERITIES_NOT_BE_NULL);
        Asserts.isFalse(lockProperties.getAcquireLockTimeout() < 0)
                .throwException(DistributedLockException.ACQUIRE_TIMEOUT_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(lockProperties.getExpire() < -1)
                .throwException(DistributedLockException.EXPIRE_MUST_BE_LARGE_THAN_MINUS_TWO);
        Asserts.isFalse(lockProperties.getRetryTimes() < 0)
                .throwException(DistributedLockException.RETRY_TIMES_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(lockProperties.getRetryIntervalTimeout() < 0)
                .throwException(DistributedLockException.RETRY_TIMEOUT_NOT_BE_LEAST_ZERO);
        Asserts.isFalse(StringUtils.isBlank(lockProperties.getName()))
                .throwException(DistributedLockException.LOCK_PREFIX_NAME_NOT_BE_NULL);
        Asserts.isFalse(CollectionUtils.isEmpty(lockServices))
                .throwException(DistributedLockException.LOCK_IMPLEMENTATION_NOT_BE_EMPTY);
    }
}
