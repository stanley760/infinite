package io.adana.infinite.framework.cache.common.core.factory;

import io.adana.infinite.framework.cache.common.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.common.core.template.CacheBuilderTemplate;
import io.adana.infinite.framework.cache.common.core.template.QuickJavaConfig;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static io.adana.infinite.framework.cache.common.core.constant.CacheConstant.DEFAULT_CACHE_NULL_VALUE;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-11 14:53
 * @version: 1.0
 */
public class RemoteCacheFactory<K, V> implements CacheFactory<K, V> {

    private final CacheBuilderTemplate<K, V> cacheBuilderTemplate;

    public RemoteCacheFactory(CacheBuilderTemplate<K, V> cacheBuilderTemplate) {
        this.cacheBuilderTemplate = cacheBuilderTemplate;
    }

    @Override
    public Cache<K, V> createCache(QuickJavaConfig config) {
        ExternalCacheBuilder<?> cacheBuilder = (ExternalCacheBuilder<?>) cacheBuilderTemplate
                .getCacheBuilder(1, config.getGroupName());
        if (cacheBuilder == null) {
            throw new CacheConfigException("no remote cache builder: " + config.getGroupName());
        }

        if (config.getExpire() != null && config.getExpire().toMillis() > 0) {
            cacheBuilder.expireAfterWrite(config.getExpire().toMillis(), TimeUnit.MILLISECONDS);
        }

        String prefix;
        if (config.getGroupPrefix() != null && config.getGroupPrefix()) {
            prefix = config.getGroupName() + "_" + config.getName();
        } else {
            prefix = config.getName();
        }
        if (cacheBuilder.getConfig().getKeyPrefixSupplier() != null) {
            Supplier<String> supplier = cacheBuilder.getConfig().getKeyPrefixSupplier();
            cacheBuilder.setKeyPrefixSupplier(() -> supplier.get() + prefix);
        } else {
            cacheBuilder.setKeyPrefix(prefix);
        }

        if (config.getKeyConvertor() != null) {
            cacheBuilder.getConfig().setKeyConvertor(config.getKeyConvertor());
        }
        if (config.getValueEncoder() != null) {
            cacheBuilder.getConfig().setValueEncoder(config.getValueEncoder());
        }
        if (config.getValueDecoder() != null) {
            cacheBuilder.getConfig().setValueDecoder(config.getValueDecoder());
        }

        cacheBuilder.setCacheNullValue(config.getCacheNullValue() != null ?
                config.getCacheNullValue() : DEFAULT_CACHE_NULL_VALUE);
        return cacheBuilder.buildCache();
    }
}
