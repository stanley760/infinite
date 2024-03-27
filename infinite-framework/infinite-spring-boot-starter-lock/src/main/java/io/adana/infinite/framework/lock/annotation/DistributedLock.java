package java.io.adana.infinite.framework.lock.annotation;

import java.io.adana.infinite.framework.lock.service.DistributedLockService;

import java.lang.annotation.*;

/**
 * @author sakura
 * @description: the annotation of distribute lock which use redission.
 * @datetime 2023-03-13 15:20
 * @version: 1.0
 */
@Documented
@Inherited
@Target(value = {ElementType.METHOD, ElementType.TYPE})
@Retention(value = RetentionPolicy.RUNTIME)
public @interface DistributedLock {

    /**
     * the value is the only identification of the data.
     *
     * @return {@link java.lang.String}
     */
    String value() default "";

    /**
     * the lock name can use within spel expression
     *
     * @return the name can be concated with the value.
     */
    String[] names() default "";

    /**
     * expiration date should be longger than the time which in excuting the business.
     *
     * @return {@link java.lang.Long} the unit is millisecond.
     */
    long expire() default -1;

    /**
     * the max time which allow to acquire the lock, and the default value is 3 seconds.
     *
     * @return {@link java.lang.Long} the unit is millisecond.
     */
    long acquireLockTimeout() default -1;


    /**
     * the result is that the configuration execute itself when the business method is finished
     *
     * @return {@link java.lang.Boolean} the flag represents the lock which can release automatically or not.
     */
    boolean lockReleaseAutomatically() default true;


    Class<? extends DistributedLockService> lockService() default DistributedLockService.class;
}
