package io.adana.infinite.framework.cache.resolver;

import io.adana.infinite.framework.cache.config.CacheAnnotationConfig;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.core.support.Cache;

/**
 * @author stanley
 * @description:
 * @date 2025-06-17 15:13
 * @version 1.0
 */
public interface CacheResolver<K, V> {

    Cache<K, V> resolveCache(
            CacheInvokeContext<K, V> invokeContext, CacheAnnotationConfig<K, V> annoConfig);
}
