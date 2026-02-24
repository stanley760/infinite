package io.adana.infinite.framework.cache.common.core.template;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-13 10:23
 * @version: 1.0
 */
public interface CacheMonitorInstaller<K, V> {
    void addMonitors(CacheManager<K, V> cacheManager, Cache<K, V> cache, QuickJavaConfig quickConfig);
}
