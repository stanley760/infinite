package io.adana.infinite.framework.cache.common.core.support.context;

import io.adana.infinite.framework.cache.common.config.provider.ConfigProvider;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.support.resolver.CacheResolver;
import io.adana.infinite.framework.cache.common.core.support.resolver.ConfigMap;
import io.adana.infinite.framework.cache.common.core.support.resolver.DefaultCacheResolver;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * @author stanley
 * @description: TODO! 缓存上下文 - 专注于上下文管理和CacheInvokeContext创建
 * @datetime 2025-06-16 15:44
 * @version: 1.0
 */
@Slf4j
public class CacheContext {

    private static ThreadLocal<Integer> cacheThreadLocal = new ThreadLocal<Integer>() {
        @Override
        protected Integer initialValue() {
            return 0;
        }
    };

    private final CacheResolver cacheResolver;

    public CacheContext(CacheManager cacheManager, ConfigProvider configProvider, GlobalCacheConfig globalCacheConfig) {
        // 使用默认的缓存解析器
        this.cacheResolver = new DefaultCacheResolver(cacheManager, configProvider, globalCacheConfig);
    }

    // 允许注入自定义的缓存解析器
    public CacheContext(CacheResolver cacheResolver) {
        this.cacheResolver = cacheResolver;
    }

    public CacheInvokeContext createCacheInvokeContext(ConfigMap configMap) {
        return newCacheInvokeContext();
    }

    public CacheResolver getCacheResolver() {
        return cacheResolver;
    }

    protected CacheInvokeContext newCacheInvokeContext() {
        return new CacheInvokeContext();
    }


    public static <T> T enableCache(Supplier<T> callback) {
        Integer var = cacheThreadLocal.get();
        try {
            varvar.getEnabledCount() + 1);
            return callback.get();
        } finally {
            var.setEnabledCount(var.getEnabledCount() - 1);
        }
    }

    protected static void enable() {
        CacheThreadLocal var = cacheThreadLocal.get();
        var.setEnabledCount(var.getEnabledCount() + 1);
    }

    protected static void disable() {
        CacheThreadLocal var = cacheThreadLocal.get();
        var.setEnabledCount(var.getEnabledCount() - 1);
    }

    protected static boolean isEnabled() {
        return cacheThreadLocal.get().getEnabledCount() > 0;
    }
}
