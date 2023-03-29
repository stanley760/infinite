package io.adana.infinite.common.lock.domain.po;

import io.adana.infinite.common.lock.service.DistributedLockService;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author sakura
 * @description: distributed lock entity.
 * @datetime 2023-03-27 17:10
 * @version: 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DistributedLockInfo {

    /**
     * the prefix name of the lock.
     */
    private String key;

    /**
     * the data is the
     */
    private String value;

    /**
     * the expiration date, the unit is a millisecond and the default is 30 sec.
     */
    private Long expire;

    /**
     * the time is the max time which the lock allows to acquire, the default value is three sec,
     * and the unit is a millisecond.
     */
    private Long acquireLockTimeout;

    /**
     * the retry times when acquire the lock failed.
     */
    private Integer retryTimes;

    /**
     * ther interval time when acquire the lock failed. the unit is a millisecond,
     * and the default value is two hundred milliseconds.
     */
    private Long retryIntervalTimeout;

    /**
     * configure one or more implementations, and load the method order by item location.
     */
    private DistributedLockService<?>[] lockServices;
}
