package io.adana.infinite.common.web.resolver.impl;

import io.adana.infinite.common.web.annotation.Idempotent;
import io.adana.infinite.common.web.resolver.IdempotentResolver;
import org.aspectj.lang.JoinPoint;

/**
 * @author ywb
 * @description: implementing idempotent which it bases on springEL expression
 * @datetime 2023-10-18 17:41
 * @version: 1.0
 */
public class IdempotentSpringELResolver implements IdempotentResolver {


    /**
     * bases on springEL expression
     *
     * @param joinPoint  AOP aspector
     * @param idempotent the annotation of idempotence
     * @return {@link java.lang.String}
     */
    @Override
    public String resolve(JoinPoint joinPoint, Idempotent idempotent) {
        // todo 基于springEL表达式实现的解析key

        return null;
    }

//    private Method getMethod(JoinPoint joinPoint) {
//        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
//        Method method = signature.getMethod();
//
//    }
}
