package io.adana.infinite.framework.cache.common.config.init;

import io.adana.infinite.framework.cache.common.core.annotation.KeyConvertor;
import io.adana.infinite.framework.cache.common.core.builder.AbstractCacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.domain.ConfigProperty;
import io.adana.infinite.framework.cache.common.core.function.ParserFunction;

import java.util.List;

/**
 * @author stanley
 * @description: cache initialization interface.
 * @datetime 2025-05-15 10:04
 * @version: 1.0
 */
public interface CacheInit<T extends CacheBuilder<T>> {

    /**
     * get the cache types.
     * @return the cache types.
     */
    List<String> getCacheTypes();

    /**
     * initialize the cache.
     * @param property the configuration property.
     * @param prefix the configuration prefix.
     * @return the cache builder.
     */
    CacheBuilder<T> initCache(ConfigProperty property, String prefix);

    /**
     * parse the configuration.
     * @param builder the cache builder.
     * @param property the configuration property.
     */
    default void parseGeneralConfig(CacheBuilder<T> builder, ConfigProperty property){
        AbstractCacheBuilder<T> acb = (AbstractCacheBuilder<T>) builder;
        acb.setKeyConvertor(new ParserFunction<>(property.getProperty("keyConvertor", KeyConvertor.FASTJSON2)));

        String expireAfterWriteInMillis = property.getProperty("expireAfterWriteInMillis");
        if (expireAfterWriteInMillis == null) {
            expireAfterWriteInMillis = property.getProperty("defaultExpireInMillis");
        }
        if (expireAfterWriteInMillis != null) {
            acb.setExpireAfterWriteIn(Long.parseLong(expireAfterWriteInMillis));
        }

        String expireAfterAccessInMillis = property.getProperty("expireAfterAccessInMillis");
        if (expireAfterAccessInMillis != null) {
            acb.setExpireAfterAccessIn(Long.parseLong(expireAfterAccessInMillis));
        }
    }


}
