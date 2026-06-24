package io.adana.infinite.framework.lock.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.function.FunctionUtils;
import io.adana.infinite.framework.lock.exception.DistributedLockException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

/**
 * @author sakura
 * @date 2023-03-17 11:48
 */
@Slf4j
@Service("redissonLockService")
@RequiredArgsConstructor
public class RedissonLockServiceImpl implements DistributedLockService<RLock> {

    private final RedissonClient redissonClient;

    /**
     * acquire the special lock
     *
     * @param key the key
     * @param expireTime expiration date.
     * @param acquireLockTimeout the max time that allow to acquire the lock.
     * @return {@link org.redisson.api.RLock}
     */
    @Override
    public RLock acquire(String key, String value, long expireTime, long acquireLockTimeout)
            throws Exception {
        RLock instance = redissonClient.getLock(key + value);
        Asserts.isFalse(Objects.isNull(instance))
                .throwException(DistributedLockException.INSTANCE_NOT_NULL);
        try {
            boolean result =
                    instance.tryLock(acquireLockTimeout, expireTime, TimeUnit.MILLISECONDS);
            return result ? instance : null;
        } catch (Exception e) {
            log.error("acquire lock error: ", e);
            throw new ServerException("acquire lock error", e);
        }
    }

    /**
     * release the special lock
     *
     * @param key the key.
     * @param value the value
     * @param instance the lock instance.
     * @return {@link java.lang.Boolean}
     */
    @Override
    public Boolean release(String key, String value, RLock instance) {
        Asserts.isFalse(Objects.isNull(instance))
                .throwException(DistributedLockException.INSTANCE_NOT_NULL);
        // Unlocks the lock and reture the result.
        AtomicBoolean result = new AtomicBoolean(false);
        FunctionUtils.run(instance.isHeldByCurrentThread())
                .handle(
                        () -> {
                            try {
                                result.set(instance.forceUnlockAsync().get());
                            } catch (InterruptedException | ExecutionException e) {
                                Thread.currentThread().interrupt();
                                log.info("unlock error: ", e);
                            }
                        },
                        () -> result.set(false));
        return result.get();
    }
}
