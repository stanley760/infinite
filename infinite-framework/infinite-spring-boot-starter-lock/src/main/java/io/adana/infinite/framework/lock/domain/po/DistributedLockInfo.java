package java.io.adana.infinite.framework.lock.domain.po;

import java.io.adana.infinite.framework.lock.service.DistributedLockService;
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
public class DistributedLockInfo<T> {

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
     * lock's implementation.
     */
    private T instance;

    /**
     * configure one or more implementations, and load the method order by item location.
     */
    private DistributedLockService<?> lockService;
}
