package io.adana.infinite.framework.lock.service;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.lock.condition.InfiniteZkCondition;
import io.adana.infinite.framework.lock.domain.constant.DistributedLockConstant;
import io.adana.infinite.framework.lock.exception.DistributedLockException;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.imps.CuratorFrameworkState;
import org.apache.curator.framework.recipes.locks.InterProcessMutex;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Service;

/**
 * @author sakura
 * @date 2023-03-21 19:36
 */
@Slf4j
@RequiredArgsConstructor
@Conditional(InfiniteZkCondition.class)
@Service("zookeeperLockService")
public class ZookeeperLockServiceImpl implements DistributedLockService<InterProcessMutex> {

    private final CuratorFramework curatorFramework;

    /**
     * acquire the special lock
     *
     * @param key the key
     * @param value the value
     * @param expireTime expiration date.
     * @param acquireLockTimeout the max time that allow to acquire the lock.
     * @return {@link InterProcessMutex}
     */
    @Override
    public InterProcessMutex acquire(
            String key, String value, long expireTime, long acquireLockTimeout) throws Exception {
        CuratorFrameworkState state = curatorFramework.getState();
        Asserts.isFalse(!CuratorFrameworkState.STARTED.equals(state))
                .throwException(DistributedLockException.CURATOR_INSTANCE_NOT_STARTED);
        final String path =
                DistributedLockConstant.ZOOKEEPER_LOCK_NODE_PATH
                        .concat(SymbolConstant.SYMBOL_FORWARDSLASH)
                        .concat(key)
                        .concat(SymbolConstant.SYMBOL_FORWARDSLASH)
                        .concat(value);
        // create a shared reentrant lock
        InterProcessMutex mutex = new InterProcessMutex(curatorFramework, path);
        try {
            // 指定时间内获取互斥锁
            boolean result = mutex.acquire(acquireLockTimeout, TimeUnit.MILLISECONDS);
            return result ? mutex : null;
        } catch (Exception e) {
            log.error("acquiring the lock that errors:", e);
            throw new ServerException("acquiring the the lock that errors:", e);
        }
    }

    /**
     * unlock the special lock.
     *
     * @param key the key.
     * @param value the value
     * @param instance the lock instance.
     * @return {@link java.lang.Boolean}
     */
    @Override
    public Boolean release(String key, String value, InterProcessMutex instance) {
        Objects.requireNonNull(instance, DistributedLockException.INSTANCE_NOT_NULL.getMsg());
        try {
            instance.release();
            return true;
        } catch (Exception e) {
            log.info("releasing the lock that errors: ", e);
        }
        return false;
    }
}
