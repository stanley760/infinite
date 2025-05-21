package io.adana.infinite.framework.cache.core.factory;

import io.adana.infinite.framework.cache.core.cache.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;

public interface CacheFactory {

    /**
     * 创建缓存
     * @param config 缓存配置
     * @return 创建的缓存实例
     */
    <K, V> Cache<K, V> createCache(QuickJavaConfig config);
}
