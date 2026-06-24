package io.adana.infinite.framework.web.resolver.impl;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.utils.encrypted.Md5Util;
import io.adana.infinite.framework.web.annotation.Idempotent;
import io.adana.infinite.framework.web.resolver.IdempotentResolver;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.aspectj.lang.JoinPoint;

/**
 * @author ywb
 * @description: the system default
 * @date 2023-10-18 17:22
 * @version 1.0
 */
public class DefaultIdempotentResolver implements IdempotentResolver {

    /**
     * using the encrypted data of method and arguements to calculate
     *
     * @param joinPoint AOP aspector
     * @param idempotent the annotation of idempotence
     * @return {@link java.lang.String }
     */
    @Override
    public String resolve(JoinPoint joinPoint, Idempotent idempotent) {
        String methodName = joinPoint.getSignature().toString();
        String argStr =
                Arrays.stream(joinPoint.getArgs())
                        .map(Object::toString)
                        .collect(Collectors.joining(SymbolConstant.SYMBOL_COMMAS));
        // avoid that the key is too long
        return Md5Util.encodeBase64ByMd5(methodName + argStr);
    }
}
