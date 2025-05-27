package io.adana.infinite.framework.cache.common.config.init;

import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.domain.ConfigProperty;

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
    void parseGeneralConfig(CacheBuilder<T> builder, ConfigProperty property);


}
