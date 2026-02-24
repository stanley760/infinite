package io.adana.infinite.framework.lock.domain;

import io.adana.infinite.framework.lock.domain.constant.DistributedLockConstant;
import io.adana.infinite.framework.lock.service.DistributedLockService;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author sakura
 * @description: some configuration of the distributed lock.
 * @datetime 2023-03-13 16:00
 * @version: 1.0
 */
@Getter
@Setter
@ConfigurationProperties(prefix = DistributedLockConstant.CONFIG_LOCK_PREFIX)
public class DistributedLockProperties {

    /**
     * the prefix name of the lock.
     */
    private String name;

    /**
     * the expiration date, the unit is a millisecond and the default is 30 sec.
     */
    private Long expire = 30000L;

    /**
     * the time is the max time which the lock allows to acquire, the default value is three sec,
     * and the unit is a millisecond.
     */
    private Long acquireLockTimeout = 3000L;

    /**
     * the retry times when acquire the lock failed.
     */
    private Integer retryTimes = 5;

    /**
     * ther interval time when acquire the lock failed. the unit is a millisecond,
     * and the default value is two hundred milliseconds.
     */
    private Long retryIntervalTimeout = 200L;

    /**
     * 锁服务实现，支持两种配置方式：
     * 1. 简单名称方式（推荐）：如 "redis"、"redisson"、"zookeeper"、"etcd"
     * 2. 类路径方式：如 "io.adana.infinite.framework.lock.service.RedisLockServiceImpl"
     */
    private Class<? extends DistributedLockService<?>> lockService;
}
