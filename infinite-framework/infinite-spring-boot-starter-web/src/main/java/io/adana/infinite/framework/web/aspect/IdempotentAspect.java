package io.adana.infinite.framework.web.aspect;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.web.annotation.Idempotent;
import io.adana.infinite.framework.web.cache.RedisCache;
import io.adana.infinite.framework.web.exception.IdempotentException;
import io.adana.infinite.framework.web.resolver.IdempotentResolver;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.logging.log4j.util.Strings;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * @author ywb
 * @description: the aspector of implementing idempotence
 * @date 2023-10-18 17:50
 * @version 1.0
 */
@Aspect
@Component
public class IdempotentAspect {

    private static final String IDEMPOTENT_KEY = "infinite:idempotent:%s";

    private static final Logger log = LoggerFactory.getLogger(IdempotentAspect.class);
    // todo 考虑改用infinite-spring-boot-starter-cache
    private final RedisCache<String, String, String> redisCache;

    private final Map<Class<? extends IdempotentResolver>, IdempotentResolver> keyResolvers;

    /**
     * the constructor
     *
     * @param redisCache the operator of redis.
     * @param resolvers the resolver list of idempotent.
     */
    public IdempotentAspect(
            RedisCache<String, String, String> redisCache, List<IdempotentResolver> resolvers) {
        this.redisCache = redisCache;
        this.keyResolvers =
                resolvers.stream()
                        .collect(
                                Collectors.toMap(
                                        IdempotentResolver::getClass, Function.identity()));
    }

    /**
     * the function located on the advice of before it.
     *
     * @param idempotent the annotation of idempotence
     * @param joinPoint AOP aspector
     */
    @Before("@annotation(idempotent)")
    private void beforeAnnotation(JoinPoint joinPoint, Idempotent idempotent) {
        log.info("invoking the annotation of idempotent...");
        log.info(
                "####the method: {}, parameters: {}",
                joinPoint.getSignature(),
                joinPoint.getArgs());
        // get the implementation class of idempotentResolver
        IdempotentResolver idempotentResolver = keyResolvers.get(idempotent.argsResolver());
        Asserts.isFalse(Objects.isNull(idempotentResolver))
                .throwException(IdempotentException.IMPLEMENTATION_NOT_NULL);

        // get the key from invoking the method which named resolve by the implementation class.
        String key = idempotentResolver.resolve(joinPoint, idempotent);
        final String specialKey = String.format(IDEMPOTENT_KEY, key);
        // todo 考虑改用infinite-spring-boot-starter-cache
        Boolean result =
                redisCache.setIfAbsent(
                        specialKey, Strings.EMPTY, idempotent.waitTimeout(), TimeUnit.MILLISECONDS);

        // the result is false that indicates the key is existed in redis.
        if (Boolean.FALSE.equals(result)) {
            log.info(
                    "[beforeAnnotation][method:({}) params:({}) is a repeatable request]",
                    joinPoint.getSignature(),
                    joinPoint.getArgs());
            throw new ServerException(
                    idempotent.message(), ResultCodeEnum.REQUEST_REPEATE_ERROR.getCode());
        }
    }
}
