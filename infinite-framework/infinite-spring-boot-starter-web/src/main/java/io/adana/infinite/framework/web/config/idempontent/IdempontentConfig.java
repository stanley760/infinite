package io.adana.infinite.framework.web.config.idempontent;

import io.adana.infinite.framework.cache.config.RedisAutoConfiguration;
import io.adana.infinite.framework.cache.config.RedisCache;
import io.adana.infinite.framework.web.aspect.IdempotentAspect;
import io.adana.infinite.framework.web.resolver.IdempotentResolver;
import io.adana.infinite.framework.web.resolver.impl.DefaultIdempotentResolver;
import io.adana.infinite.framework.web.resolver.impl.IdempotentSpringELResolver;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;

import java.util.List;

/**
 * @author ywb
 * @description: idempontent autoConfiguration
 * @datetime 2023-10-18 17:56
 * @version: 1.0
 */
@Import(RedisCache.class)
@AutoConfiguration(after = RedisAutoConfiguration.class)
public class IdempontentConfig {

    /**
     * create the bean of idempotent aspect.
     *
     * @param redisCache the redisTemplate operator.
     * @param resolvers  the key resolver.
     * @return {@link IdempotentAspect}
     */
    @Bean
    public IdempotentAspect idempotentAspect(RedisCache<String, String, String> redisCache,
                                             List<IdempotentResolver> resolvers) {
        return new IdempotentAspect(redisCache, resolvers);
    }

    /**
     * create the bean
     *
     * @return {@link DefaultIdempotentResolver}
     * @author stanley
     * @date 2023/10/21 14:26:11
     */
    @Bean
    public DefaultIdempotentResolver defaultIdempotentResolver() {
        return new DefaultIdempotentResolver();
    }

    /**
     * create the bean of springElResolver
     *
     * @return {@link IdempotentSpringELResolver}
     * @author stanley
     * @date 2023/10/21 14:21:30
     */
    @Bean
    public IdempotentSpringELResolver idempotentSpringElResolver() {
        return new IdempotentSpringELResolver();
    }
}
