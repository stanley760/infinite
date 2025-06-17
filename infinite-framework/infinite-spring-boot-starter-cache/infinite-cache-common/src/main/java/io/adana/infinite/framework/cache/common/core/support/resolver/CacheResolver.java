package io.adana.infinite.framework.cache.common.core.support.resolver;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.support.config.CacheAnnotationConfig;
import io.adana.infinite.framework.cache.common.core.support.context.CacheInvokeContext;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-17 15:13
 * @version: 1.0
 */
public interface CacheResolver<K, V> {

    Cache<K, V> resolveCache(CacheInvokeContext<K, V> invokeContext, CacheAnnotationConfig<K, V> annoConfig, ConfigMap<K, V> configMap);
}
