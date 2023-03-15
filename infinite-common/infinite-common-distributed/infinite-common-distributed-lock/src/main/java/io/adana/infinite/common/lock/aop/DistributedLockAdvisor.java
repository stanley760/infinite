package io.adana.infinite.common.lock.aop;


import io.adana.infinite.common.lock.annotation.DistributedLock;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.aopalliance.aop.Advice;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.AbstractPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.core.Ordered;
import org.springframework.lang.NonNull;

import java.io.Serializable;

/**
 * @author sakura
 * @description:
 * @datetime 2023-03-14 14:25
 * @version: 1.0
 */
@Getter
@EqualsAndHashCode(callSuper = true)
public class DistributedLockAdvisor extends AbstractPointcutAdvisor implements BeanFactoryAware, Serializable {

    private static final long serialVersionUID = -1213037135742364203L;

    private final Advice advice;

    private final Pointcut pointcut = new AnnotationMatchingPointcut(null, DistributedLock.class, true);

    public DistributedLockAdvisor(@NonNull DistributedLockInterceptor interceptor) {
        this.advice = interceptor;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public void setBeanFactory(@NonNull BeanFactory beanFactory) throws BeansException {
        if (this.advice instanceof BeanFactoryAware) {
            ((BeanFactoryAware) this.advice).setBeanFactory(beanFactory);
        }
    }
}
