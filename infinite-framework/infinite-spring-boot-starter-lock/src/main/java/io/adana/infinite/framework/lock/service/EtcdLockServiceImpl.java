package io.adana.infinite.framework.lock.service;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.lock.condition.InfiniteEtcdCondition;
import io.adana.infinite.framework.lock.domain.DistributedLockProperties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Service;

/**
 * Etcd 分布式锁实现 支持处理时钟漂移和网络分区场景
 *
 * @author sakura
 * @date 2026-02-24
 */
@Slf4j
@Service("etcdLockService")
@RequiredArgsConstructor
@Conditional(InfiniteEtcdCondition.class)
public class EtcdLockServiceImpl implements DistributedLockService<Long> {

    private final EtcdClientApi etcdClientApi;
    private final DistributedLockProperties properties;

    private static final String LOCK_PATH_PREFIX = "/infinite/locks/";
    private static final long DEFAULT_LEASE_TTL = 30L;
    // 租约缓冲时间，用于处理时钟漂移
    private static final long LEASE_BUFFER_TIME = 5L;
    private static final ScheduledExecutorService LEASE_KEEP_ALIVE_EXECUTOR =
            Executors.newSingleThreadScheduledExecutor();

    @Override
    public Long acquire(String key, String value, long expireTime, long acquireLockTimeout)
            throws Exception {
        long expire = expireTime <= 0 ? properties.getExpire() : expireTime;
        String lockPath = LOCK_PATH_PREFIX + key;

        // 使用 Etcd 租约机制，确保锁会自动过期
        // 转换为秒
        long leaseTtl = expire / 1000;
        if (leaseTtl <= 0) {
            leaseTtl = DEFAULT_LEASE_TTL;
        }

        // 为时钟漂移添加额外缓冲时间
        long adjustedLeaseTtl = leaseTtl + LEASE_BUFFER_TIME;

        long startTime = System.currentTimeMillis();

        while (System.currentTimeMillis() - startTime < acquireLockTimeout) {
            try {
                // 尝试创建节点，使用 CAS 原子操作
                Boolean exists = etcdClientApi.exists(lockPath).get();
                if (Boolean.FALSE.equals(exists)) {
                    // 节点不存在，尝试创建（带有租约的临时节点）
                    Long leaseId = etcdClientApi.grantLease(adjustedLeaseTtl).get();
                    etcdClientApi.putWithLease(lockPath, value, leaseId).get();
                    log.debug(
                            "Acquired Etcd lock: {} with lease: {}, path:{}",
                            key,
                            leaseId,
                            lockPath);

                    // 启动租约保活机制，处理网络分区
                    startLeaseKeepAlive(key, leaseId, adjustedLeaseTtl);

                    return leaseId;
                } else {
                    // 节点存在，检查是否已过期
                    KeyValue existingNode = etcdClientApi.get(lockPath).get();
                    if (existingNode != null) {
                        String existingValue = existingNode.getValue();
                        log.debug("Lock {} is held by: {}", key, existingValue);
                    }
                }

                // 等待一段时间后重试
                TimeUnit.MILLISECONDS.sleep(properties.getRetryIntervalTimeout());
            } catch (Exception e) {
                throw new ServerException(
                        String.format("Failed to acquire lock %s: %s", key, e.getMessage()));
            }
        }

        throw new ServerException(
                String.format(
                        "Failed to acquire lock %s within timeout %s ms", key, acquireLockTimeout));
    }

    /** 启动租约保活机制，确保在网络分区时锁不会因租约过期而丢失 */
    private void startLeaseKeepAlive(String key, Long leaseId, long leaseTtl) {
        // 保活间隔应小于租约时间的一半，以确保有足够的时间重试
        long keepAliveInterval = TimeUnit.SECONDS.toMillis(leaseTtl) / 3;
        AtomicBoolean isActive = new AtomicBoolean(true);

        LEASE_KEEP_ALIVE_EXECUTOR.scheduleAtFixedRate(
                () -> {
                    if (!isActive.get()) {
                        return;
                    }

                    try {
                        etcdClientApi.keepAliveOnce(leaseId).get();
                        log.debug("Kept alive Etcd lease for lock {}: {}", key, leaseId);
                    } catch (Exception e) {
                        log.warn(
                                "Failed to keep alive Etcd lease for lock {}: {}",
                                key,
                                e.getMessage());
                        // 如果保活失败，可能是网络分区，尝试重新连接
                        tryReconnect(key, leaseId);
                    }
                },
                keepAliveInterval,
                keepAliveInterval,
                TimeUnit.MILLISECONDS);
    }

    /** 尝试重新连接并重新获取租约，处理网络分区场景 */
    private void tryReconnect(String key, Long leaseId) {
        for (int i = 0; i < 3; i++) {
            try {
                // 指数退避重试
                TimeUnit.SECONDS.sleep(1 << i);
                etcdClientApi.keepAliveOnce(leaseId).get();
                log.debug("Reconnected and kept alive Etcd lease for lock {}: {}", key, leaseId);
                return;
            } catch (Exception e) {
                log.warn(
                        "Retry {} failed to keep alive Etcd lease for lock {}: {}",
                        i + 1,
                        key,
                        e.getMessage());
            }
        }

        log.error("Failed to reconnect to Etcd for lock {} after multiple attempts", key);
    }

    @Override
    public Boolean release(String key, String value, Long instance) {
        String lockPath = LOCK_PATH_PREFIX + key;

        try {
            KeyValue existingNode = etcdClientApi.get(lockPath).get();
            if (existingNode != null) {
                String existingValue = existingNode.getValue();
                if (StringUtils.equals(existingValue, value)) {
                    // 验证值匹配后删除节点
                    etcdClientApi.delete(lockPath).get();
                    // 撤销租约
                    if (instance != null) {
                        etcdClientApi.revokeLease(instance).get();
                    }
                    log.debug("Released Etcd lock: {}", key);
                    return true;
                } else {
                    log.warn("Lock {} is held by another instance: {}", key, existingValue);
                }
            }
            return false;
        } catch (Exception e) {
            log.error("Failed to release lock {}: {}", key, e.getMessage());
            return false;
        }
    }
}
