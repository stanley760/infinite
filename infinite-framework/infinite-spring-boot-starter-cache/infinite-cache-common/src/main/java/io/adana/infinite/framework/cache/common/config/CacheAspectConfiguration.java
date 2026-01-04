package io.adana.infinite.framework.cache.common.config;

import io.adana.infinite.framework.cache.common.config.aspecj.CacheAspect;
import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.core.annotation.config.ConfigMap;
import io.adana.infinite.framework.cache.common.core.handle.CacheHandleExecutor;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.resolver.CacheResolver;
import io.adana.infinite.framework.cache.common.core.resolver.DefaultCacheResolver;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheHandleStrategy;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheInvalidateHandleStrategy;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheInvokeHandleStrategy;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheUpdateHandleStrategy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

import java.util.List;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-20 10:05
 * @version: 1.0
 */
@Configuration
@SuppressWarnings({"rawtypes", "unchecked"})
public class CacheAspectConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheAspect cacheAspect(ApplicationContext applicationContext, ConfigMap configMap, GlobalCacheConfig<?> globalCacheConfig, CacheHandleExecutor cacheHandleExecutor) {
        return new CacheAspect(applicationContext, configMap, globalCacheConfig, cacheHandleExecutor);
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public ConfigMap configMap() {
        return new ConfigMap();
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public GlobalCacheConfig globalCacheConfig() {
        // 从 Spring Environment 中读取配置
        return new GlobalCacheConfig();
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheResolver cacheResolver(@Autowired(required = false) CacheManager cacheManager,
                                       @Autowired(required = false) ConfigProvider configProvider) {
        if (cacheManager == null || configProvider == null) {
            // 处理 Bean 不存在的情况，或者抛出异常
            throw new IllegalStateException("CacheManager or ConfigProvider not found");
        }
        return new DefaultCacheResolver(cacheManager, configProvider);
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheInvokeHandleStrategy cacheInvokeHandleStrategy(CacheResolver cacheResolver) {
        return new CacheInvokeHandleStrategy(cacheResolver);
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheUpdateHandleStrategy cacheUpdateHandleStrategy(CacheResolver cacheResolver) {
        return new CacheUpdateHandleStrategy(cacheResolver);
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheInvalidateHandleStrategy cacheInvalidateHandleStrategy(CacheResolver cacheResolver) {
        return new CacheInvalidateHandleStrategy(cacheResolver);
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheHandleExecutor cacheHandleExecutor(List<CacheHandleStrategy> strategies) {
        return new CacheHandleExecutor(strategies);
    }
}
