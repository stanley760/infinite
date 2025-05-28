package io.adana.infinite.framework.cache.common.core.builder;

import io.adana.infinite.framework.cache.common.core.cache.CacheConfig;
import io.adana.infinite.framework.cache.common.core.cache.external.ExternalCacheConfig;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-28 15:43
 * @version: 1.0
 */
public class ExternalCacheBuilder extends AbstractCacheBuilder<ExternalCacheBuilder>{
    @Override
    public <K, V> CacheConfig<K, V> getConfig() {
        if (config == null) {
            config = new ExternalCacheConfig<>();
        }
        return (ExternalCacheConfig) config;
    }

    // TODO 实现一下属性的赋值获取值方法

    // keyPrefix

    // valueEncoder

    // valueDecoder

    // broadcastChannel
}
