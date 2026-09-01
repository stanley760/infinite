package io.adana.infinite.framework.web.config.idempontent;

import io.adana.infinite.framework.cache.common.config.CacheAutoConfiguration;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import io.adana.infinite.framework.web.aspect.IdempotentAspect;
import io.adana.infinite.framework.web.resolver.IdempotentResolver;
import io.adana.infinite.framework.web.resolver.impl.DefaultIdempotentResolver;
import io.adana.infinite.framework.web.resolver.impl.IdempotentSpringELResolver;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * idempontent autoConfiguration
 *
 * @author ywb
 * @date 2023-10-18 17:56
 * @version 1.0
 */
@AutoConfiguration(after = CacheAutoConfiguration.class)
public class IdempontentConfig {

    /**
     * Create the idempotent cache instance backed by the cache framework.
     *
     * @param cacheManager the cache manager provided by infinite-spring-boot-starter-cache
     * @return {@link Cache}
     */
    @Bean
    public Cache<String, String> idempotentCache(CacheManager<String, String> cacheManager) {
        return cacheManager.getOrCreateCache(
                QuickJavaConfig.newBuilder("idempotent").expire(Duration.ofDays(1)).build());
    }

    /**
     * create the bean of idempotent aspect.
     *
     * @param idempotentCache new instance by CacheManager.
     * @param resolvers the key resolver.
     * @return {@link IdempotentAspect}
     */
    @Bean
    public IdempotentAspect idempotentAspect(
            @Qualifier("idempotentCache") Cache<String, String> idempotentCache,
            List<IdempotentResolver> resolvers) {
        return new IdempotentAspect(idempotentCache, resolvers);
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
