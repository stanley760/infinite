package io.adana.infinite.common.lock.builder;

import org.aopalliance.intercept.MethodInvocation;

public interface DistributedLockKeyBuilder {

    /**
     * the name is which assemble with the annotation of DistributedLock's value.
     *
     * @param methodInvocation description of an invocation to a method
     * @param keys some defined key's name
     * @return {@link java.lang.String}
     */
    String assembleDistributedLockKey(MethodInvocation methodInvocation, String... keys);
}
