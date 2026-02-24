package io.adana.infinite.framework.web.resolver;

import io.adana.infinite.framework.web.annotation.Idempotent;
import org.aspectj.lang.JoinPoint;

/**
 * @author ywb
 * @description: the resolver interface with the function of implementing idempotence
 * @datetime 2023-10-18 17:18
 * @version: 1.0
 */
public interface IdempotentResolver {

    /**
     * resolve the special key
     *
     * @param idempotent the annotation of idempotence
     * @param joinPoint  AOP aspector
     * @return {@link java.lang.String}
     */
    String resolve(JoinPoint joinPoint, Idempotent idempotent);
}
