package io.adana.infinite.framework.cache.context;

import io.adana.infinite.framework.cache.annotation.Invoker;
import io.adana.infinite.framework.cache.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.config.ConfigMap;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.resolver.CacheResolver;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Method;

/**
 * @author stanley
 * @description: 缓存调用上下文 - 纯数据载体
 * @date 2025-06-17 15:12
 * @version 1.0
 */
@Getter
@Setter
public class CacheInvokeContext<K, V> {

    private Invoker invoker;

    private Method method;

    private Object[] args;

    private CacheInvokeConfig<K, V> cacheInvokeConfig;

    private Object targetObject;

    private Object result;

    private String[] hiddenPackages;

    private CacheResolver<K, V> cacheResolver;

    private ConfigMap<K, V> configMap;

    public Cache<K, V> getCache(CacheExtendAnnotationConfig<K, V> config) {
        if (cacheResolver == null) {
            throw new IllegalStateException("CacheResolver not set");
        }
        return cacheResolver.resolveCache(this, config);
    }
}
