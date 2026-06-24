package io.adana.infinite.framework.cache.common.config.init;

import io.adana.infinite.framework.cache.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;

/**
 * @author stanley
 * @description:
 * @date 2026-02-10 11:30
 * @version 1.0
 */
public abstract class EmbeddedCacheAutoInitialize
        extends AbstractCacheInitialize<EmbeddedCacheBuilder> {

    public void parseGeneralConfig(EmbeddedCacheBuilder cacheBuilder, ConfigProperty property) {

        super.parseGeneralConfig(cacheBuilder, property);

        cacheBuilder.limit(
                Integer.parseInt(
                        property.getProperty(
                                "limit", String.valueOf(CacheConstant.DEFAULT_LOCAL_LIMIT))));
    }
}
