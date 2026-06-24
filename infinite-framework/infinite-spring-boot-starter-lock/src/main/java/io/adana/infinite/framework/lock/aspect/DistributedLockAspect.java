package io.adana.infinite.framework.lock.aspect;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.lock.annotation.DistributedLock;
import io.adana.infinite.framework.lock.builder.DistributedLockKeyBuilder;
import io.adana.infinite.framework.lock.domain.DistributedLockProperties;
import io.adana.infinite.framework.lock.domain.constant.DistributedLockConstant;
import io.adana.infinite.framework.lock.domain.po.DistributedLockInfo;
import io.adana.infinite.framework.lock.exception.DistributedLockException;
import io.adana.infinite.framework.lock.factory.DistributedLockFactory;
import io.adana.infinite.framework.lock.service.DistributedLockService;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 * @description:
 * @date 2023-03-28 17:03
 * @version 1.0
 */
@Aspect
@Component
@RequiredArgsConstructor
public class DistributedLockAspect {

    private final DistributedLockProperties lockProperties;

    private final DistributedLockKeyBuilder keyBuilder;

    private final DistributedLockFactory factory;

    @Around(value = "@annotation(distributedLock)", argNames = "joinPoint,distributedLock")
    public Object invokeAnnotation(ProceedingJoinPoint joinPoint, DistributedLock distributedLock)
            throws Throwable {
        Asserts.isFalse(Objects.isNull(distributedLock))
                .throwException(DistributedLockException.ANNOTATION_VALUE_NOT_EMPTY);
        Signature signature = joinPoint.getSignature();
        // return the class, interface, or aspect that declared this member
        Class<?> type = signature.getDeclaringType();
        // get the target class of the given bean instance.
        Class<?> target = AopProxyUtils.ultimateTargetClass(joinPoint.getTarget());
        // the result is which the target object equals with the source.
        if (!Objects.equals(target, type)) {
            return joinPoint.proceed();
        }
        DistributedLockInfo lockInfo = null;
        try {
            // the lock's name can be assembled from the configuration.
            String prefixName = lockProperties.getName();
            String lockName =
                    (StringUtils.isBlank(prefixName)
                                    ? DistributedLockConstant.DEFAULT_LOCK_PREFIX
                                    : prefixName)
                            .concat(SymbolConstant.SYMBOL_COLON)
                            .concat(
                                    StringUtils.isNotBlank(distributedLock.value())
                                            ? distributedLock.value()
                                            : getCompletePackageName(joinPoint))
                            .concat(SymbolConstant.SYMBOL_HASH)
                            .concat(
                                    keyBuilder.assembleDistributedLockKey(
                                            joinPoint, distributedLock.names()));
            // acquire the lock
            @SuppressWarnings("unchecked")
            Class<? extends DistributedLockService<?>> lockServiceClass =
                    (Class<? extends DistributedLockService<?>>) distributedLock.lockService();
            lockInfo =
                    factory.acquire(
                            lockName,
                            distributedLock.value(),
                            distributedLock.expire(),
                            distributedLock.acquireLockTimeout(),
                            lockServiceClass);
            Asserts.isFalse(Objects.isNull(lockInfo))
                    .throwException(DistributedLockException.ACQUIRE_LOCK_FAILURE);
            return joinPoint.proceed();
        } finally {
            if (Objects.nonNull(lockInfo) && distributedLock.lockReleaseAutomatically()) {
                Boolean release = factory.release(lockInfo);
                Asserts.isFalse(release)
                        .throwException(DistributedLockException.RELEASE_LOCK_FAILURE);
            }
        }
    }

    /**
     * get a complete package name.
     *
     * @param point link ProceedingJoinPoint
     * @return {@link java.lang.String}
     */
    private String getCompletePackageName(ProceedingJoinPoint point) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        String typeName = signature.getMethod().getDeclaringClass().getName();
        String methodName = signature.getMethod().getName();
        return typeName + methodName;
    }
}
