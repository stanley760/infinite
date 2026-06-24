package io.adana.infinite.framework.cache.core.factory;

import io.adana.infinite.framework.cache.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.core.domain.enums.CacheType;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.CacheBuilderTemplate;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description:
 * @date 2025-05-21 15:18
 * @version 1.0
 */
public class LocalCacheFactory<K, V> implements CacheFactory<K, V> {

    private final CacheBuilderTemplate<K, V> cacheBuilderTemplate;

    public LocalCacheFactory(CacheBuilderTemplate<K, V> cacheBuilderTemplate) {
        this.cacheBuilderTemplate = cacheBuilderTemplate;
    }

    @Override
    public Cache<K, V> createCache(QuickJavaConfig config) {
        EmbeddedCacheBuilder cacheBuilder =
                (EmbeddedCacheBuilder)
                        cacheBuilderTemplate.getCacheBuilder(0, config.getGroupName());
        if (cacheBuilder == null) {
            throw new CacheConfigException("no local cache builder: " + config.getGroupName());
        }

        if (config.getLocalLimit() != null && config.getLocalLimit() > 0) {
            cacheBuilder.setLimit(config.getLocalLimit());
        }
        if (config.getCacheType() == CacheType.MIXED
                && config.getLocalExpire() != null
                && config.getLocalExpire().toMillis() > 0) {
            cacheBuilder.expireAfterWrite(
                    config.getLocalExpire().toMillis(), TimeUnit.MILLISECONDS);
        } else if (config.getExpire() != null && config.getExpire().toMillis() > 0) {
            cacheBuilder.expireAfterWrite(config.getExpire().toMillis(), TimeUnit.MILLISECONDS);
        }
        if (config.getKeyConvertor() != null) {
            cacheBuilder.getConfig().setKeyConvertor(config.getKeyConvertor());
        }
        cacheBuilder.setCacheNullValue(
                config.getCacheNullValue() != null ? config.getCacheNullValue() : false);
        return cacheBuilder.buildCache();
    }
}
