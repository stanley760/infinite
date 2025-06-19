package io.adana.infinite.framework.cache.common.core.context;

import io.adana.infinite.framework.cache.common.config.provider.ConfigProvider;
import io.adana.infinite.framework.cache.common.core.factory.context.CacheContextFactory;
import io.adana.infinite.framework.cache.common.core.factory.context.DefaultCacheContextFactory;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.resolver.CacheResolver;
import io.adana.infinite.framework.cache.common.core.annotation.config.ConfigMap;
import io.adana.infinite.framework.cache.common.core.resolver.DefaultCacheResolver;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description: 缓存上下文 - 专注于上下文管理和CacheInvokeContext创建
 * @datetime 2025-06-16 15:44
 * @version: 1.0
 */
@Slf4j
public class CacheContext<K, V> {

    @Getter
    private final CacheResolver<K, V> cacheResolver;

    @Getter
    private final CacheContextFactory<K, V> cacheContextFactory;

    public CacheContext(CacheManager<K, V> cacheManager, ConfigProvider<K, V> configProvider) {
        this.cacheResolver = new DefaultCacheResolver<>(cacheManager, configProvider);
        this.cacheContextFactory = new DefaultCacheContextFactory<>();
    }

    public CacheContext(CacheResolver<K, V> cacheResolver,  CacheContextFactory<K, V> cacheContextFactory) {
        this.cacheResolver = cacheResolver;
        this.cacheContextFactory = cacheContextFactory;
    }

    public CacheInvokeContext<K, V> createCacheInvokeContext(ConfigMap<K, V> configMap) {
        CacheInvokeContext<K, V> context = cacheContextFactory.newInvokeContext();
        context.setCacheResolver(cacheResolver);
        context.setConfigMap(configMap);
        return context;
    }
}
