package io.adana.infinite.common.lock.aop;

import io.adana.infinite.common.dependencies.domain.consts.SymbolConstant;
import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.dependencies.utils.CommonUtil;
import io.adana.infinite.common.lock.annotation.DistributedLock;
import io.adana.infinite.common.lock.builder.DistributedLockKeyBuilder;
import io.adana.infinite.common.lock.domain.DistributedLockProperties;
import io.adana.infinite.common.lock.domain.constant.DistributedLockConstant;
import io.adana.infinite.common.lock.exception.DistributedLockException;
import io.adana.infinite.common.lock.service.DistributedLockService;
import lombok.RequiredArgsConstructor;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.util.Objects;

/**
 * @author sakura
 * @description:
 * @datetime 2023-03-13 15:58
 * @version: 1.0
 */
@RequiredArgsConstructor
public class DistributedLockInterceptor implements MethodInterceptor {

    private final DistributedLockProperties distributedLockProperties;

    private final DistributedLockKeyBuilder distributedLockKeyBuilder;

    private final DistributedLockService distributedLockService;

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {

        Class<?> target = AopProxyUtils.ultimateTargetClass(invocation.getThis());
        // the result is which the target object equals with the source.
        if (!Objects.equals(target, invocation.getThis().getClass())) {
            return invocation.proceed();
        }
        // get all attributions of the annotation which named DistributedLock
        DistributedLock distributedLock = AnnotatedElementUtils.findMergedAnnotation(invocation.getMethod(),
                DistributedLock.class);
        Asserts.isFalse(Objects.isNull(distributedLock)).throwException(DistributedLockException.ANNOTATION_VALUE_NOT_EMPTY);
        // the lock's name can be assembled from the configuration.
        String prefixName = distributedLockProperties.getName();
        String lockName = StringUtils.isBlank(prefixName) ? DistributedLockConstant.DEFAULT_LOCK_PREFIX : prefixName;
        // assemble a lock name which is completed.
        lockName.concat(SymbolConstant.SYMBOL_COLON)
                .concat(StringUtils.isNotBlank(distributedLock.value()) ? distributedLock.value() : invocation.getMethod().getDeclaringClass().getName() + invocation.getMethod().getName())
                .concat(SymbolConstant.SYMBOL_HASH)
                .concat(distributedLockKeyBuilder.assembleDistributedLockKey(invocation, distributedLock.names()));
        String lockValue = CommonUtil.getUuid();
        // call the

        // todo 调用factory方法
        //distributedLockService.acquire(lockName, lockValue, distributedLock.expire(), distributedLock.acquireLockTimeout());
        return null;
    }
}
