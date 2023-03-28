package io.adana.infinite.common.lock.aspect;

import io.adana.infinite.common.lock.annotation.DistributedLock;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 * @description:
 * @datetime 2023-03-28 17:03
 * @version: 1.0
 */
@Aspect
@Component
public class DistributedLockAspect {

    @Around("@annotation(distributedLock)")
    public Object invokeAnnotation(ProceedingJoinPoint joinPoint, DistributedLock distributedLock) throws Throwable {
        // todo
//        Class<?> target = AopProxyUtils.ultimateTargetClass(invocation.getThis());
//        // the result is which the target object equals with the source.
//        if (!Objects.equals(target, invocation.getThis().getClass())) {
//            return invocation.proceed();
//        }
//        // get all attributions of the annotation which named DistributedLock
//        DistributedLock distributedLock = AnnotatedElementUtils.findMergedAnnotation(invocation.getMethod(),
//                DistributedLock.class);
//        Asserts.isFalse(Objects.isNull(distributedLock)).throwException(DistributedLockException.ANNOTATION_VALUE_NOT_EMPTY);
//        // the lock's name can be assembled from the configuration.
//        String prefixName = distributedLockProperties.getName();
//        String lockName = StringUtils.isBlank(prefixName) ? DistributedLockConstant.DEFAULT_LOCK_PREFIX : prefixName;
//        // assemble a lock name which is completed.
//        lockName.concat(SymbolConstant.SYMBOL_COLON)
//                .concat(StringUtils.isNotBlank(distributedLock.value()) ? distributedLock.value() : invocation.getMethod().getDeclaringClass().getName() + invocation.getMethod().getName())
//                .concat(SymbolConstant.SYMBOL_HASH)
//                .concat(distributedLockKeyBuilder.assembleDistributedLockKey(invocation, distributedLock.names()));
//        String lockValue = CommonUtil.getUuid();
//        // call the
//
//        // todo 调用factory方法
//        //distributedLockService.acquire(lockName, lockValue, distributedLock.expire(), distributedLock.acquireLockTimeout());
//        return null;
        return joinPoint.proceed();
    }
}
