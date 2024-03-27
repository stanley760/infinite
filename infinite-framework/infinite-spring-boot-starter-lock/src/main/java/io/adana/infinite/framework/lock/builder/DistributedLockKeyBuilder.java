package java.io.adana.infinite.framework.lock.builder;

import org.aspectj.lang.ProceedingJoinPoint;

/**
 * @author sakura
 * @date 2023-03-30 14:04
 */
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
