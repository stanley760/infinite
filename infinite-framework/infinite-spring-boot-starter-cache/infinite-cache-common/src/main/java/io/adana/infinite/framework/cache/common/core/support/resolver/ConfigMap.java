package io.adana.infinite.framework.cache.common.core.support.resolver;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.common.core.support.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.common.core.support.config.CacheInvokeConfig;

import java.util.concurrent.ConcurrentHashMap;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-17 15:28
 * @version: 1.0
 */
public class ConfigMap<K, V> {

    private final ConcurrentHashMap<String, CacheInvokeConfig<K, V>> methodInfoMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CacheExtendAnnotationConfig<K, V>> cacheNameMap = new ConcurrentHashMap<>();

    public void putByMethodInfo(String key, CacheInvokeConfig<K, V> config) {
        methodInfoMap.put(key, config);
        CacheExtendAnnotationConfig<K, V> cac = config.getCacheExtendAnnotationConfig();
        if (cac != null && !CacheConstant.isUndefined(cac.getName())) {
            cacheNameMap.put(cac.getGroup() + "_" + cac.getName(), cac);
        }
    }

    public CacheInvokeConfig<K, V> getByMethodInfo(String key) {
        return methodInfoMap.get(key);
    }

    public CacheExtendAnnotationConfig<K, V> getByCacheName(String area, String cacheName) {
        return cacheNameMap.get(area + "_" + cacheName);
    }
}
