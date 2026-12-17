package io.adana.infinite.framework.cache.config;

import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author stanley
 * @description:
 * @date 2025-06-17 15:28
 * @version 1.0
 */
public class ConfigMap<K, V> {

    private final ConcurrentHashMap<String, CacheInvokeConfig<K, V>> methodInfoMap =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CacheExtendAnnotationConfig<K, V>> cacheNameMap =
            new ConcurrentHashMap<>();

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

    /** 方法级缓存配置的只读快照，供管理端枚举缓存声明使用 */
    public java.util.Map<String, CacheInvokeConfig<K, V>> getMethodInfoSnapshot() {
        return java.util.Map.copyOf(methodInfoMap);
    }

    /** 缓存名级配置的只读快照：key 为 group_cacheName */
    public java.util.Map<String, CacheExtendAnnotationConfig<K, V>> getCacheNameSnapshot() {
        return java.util.Map.copyOf(cacheNameMap);
    }
}
