package io.adana.infinite.framework.cache.core.template;

import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.Cache;

/**
 * @author stanley
 * @description:
 * @date 2025-06-13 10:23
 * @version 1.0
 */
public interface CacheMonitorInstaller<K, V> {
    void addMonitors(
            CacheManager<K, V> cacheManager, Cache<K, V> cache, QuickJavaConfig quickConfig);
}
