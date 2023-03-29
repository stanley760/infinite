package io.adana.infinite.common.lock.builder;

import org.aspectj.lang.ProceedingJoinPoint;

public interface DistributedLockKeyBuilder {

    /**
     * the name is which assemble with the annotation of DistributedLock's value.
     *
     * @param point description of an invocation to a method
     * @param keys some defined key's name
     * @return {@link java.lang.String}
     */
    String assembleDistributedLockKey(ProceedingJoinPoint point, String... keys);
}
