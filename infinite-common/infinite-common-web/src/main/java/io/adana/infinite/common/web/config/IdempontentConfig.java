package io.adana.infinite.common.web.config;

import io.adana.infinite.common.cache.config.RedisCache;
import io.adana.infinite.common.cache.config.RedisConfig;
import io.adana.infinite.common.web.aspect.IdempotentAspect;
import io.adana.infinite.common.web.resolver.IdempotentResolver;
import io.adana.infinite.common.web.resolver.impl.DefaultIdempotentResolver;
import io.adana.infinite.common.web.resolver.impl.IdempotentSpringELResolver;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import java.util.List;

/**
 * @author ywb
 * @description: idempontent autoConfiguration
 * @datetime 2023-10-18 17:56
 * @version: 1.0
 */
@AutoConfiguration(after = RedisConfig.class)
public class IdempontentConfig {

    /**
     * create the bean of idempotent aspect.
     *
     * @param redisCache the redisTemplate operator.
     * @param resolvers the key resolver.
     * @return {@link IdempotentAspect}
     */
    @Bean
    public IdempotentAspect idempotentAspect(RedisCache<String, String> redisCache, List<IdempotentResolver> resolvers) {
        return new IdempotentAspect(redisCache, resolvers);
    }

    /**
     * create the bean
     *
     * @author stanley
     * @date 2023/10/21 14:26:11
     * @return {@link DefaultIdempotentResolver}
     */
    @Bean
    public DefaultIdempotentResolver defaultIdempotentResolver() {
        return new DefaultIdempotentResolver();
    }

    /**
     * create the bean of springElResolver
     * @author stanley
     * @date 2023/10/21 14:21:30
     * @return {@link IdempotentSpringELResolver}
     */
    @Bean
    public IdempotentSpringELResolver idempotentSpringElResolver() {
        return new IdempotentSpringELResolver();
    }
}
