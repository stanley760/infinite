package io.adana.infinite.framework.cache.common.core.factory;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.template.QuickJavaConfig;

/**
 * @author stanley
 */
public interface CacheFactory<K, V> {

    /**
     * 创建缓存
     * @param config 缓存配置
     * @return 创建的缓存实例
     */
    Cache<K, V> createCache(QuickJavaConfig config);
}
