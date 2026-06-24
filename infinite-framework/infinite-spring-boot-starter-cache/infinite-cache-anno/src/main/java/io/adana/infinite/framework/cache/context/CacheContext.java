package io.adana.infinite.framework.cache.context;

import io.adana.infinite.framework.cache.config.ConfigMap;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.resolver.CacheResolver;
import io.adana.infinite.framework.cache.resolver.DefaultCacheResolver;
import io.adana.infinite.framework.cache.support.ConfigProvider;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description: 缓存上下文 - 专注于上下文管理和CacheInvokeContext创建
 * @date 2025-06-16 15:44
 * @version 1.0
 */
@Getter
@Slf4j
public class CacheContext<K, V> {

    private final CacheResolver<K, V> cacheResolver;

    private final CacheContextFactory<K, V> cacheContextFactory;

    public CacheContext(CacheManager<K, V> cacheManager, ConfigProvider<K, V> configProvider) {
        this.cacheResolver = new DefaultCacheResolver<>(cacheManager, configProvider);
        this.cacheContextFactory = new DefaultCacheContextFactory<>();
    }

    public CacheContext(
            CacheResolver<K, V> cacheResolver, CacheContextFactory<K, V> cacheContextFactory) {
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
