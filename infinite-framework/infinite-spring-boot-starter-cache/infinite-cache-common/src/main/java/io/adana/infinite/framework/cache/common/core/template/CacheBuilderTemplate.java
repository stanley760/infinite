package io.adana.infinite.framework.cache.common.core.template;

import io.adana.infinite.framework.cache.common.core.builder.AbstractCacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import lombok.Getter;

import java.util.Map;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 15:07
 * @version: 1.0
 */
@Getter
public class CacheBuilderTemplate {
    private final boolean penetrationProtect;
    private final Map<String, CacheBuilder<?>>[] cacheBuilders;

    @SafeVarargs
    public CacheBuilderTemplate(boolean penetrationProtect, Map<String, CacheBuilder<?>>... cacheBuilders) {
        this.penetrationProtect = penetrationProtect;
        this.cacheBuilders = cacheBuilders;
    }

    public CacheBuilder<?> getCacheBuilder(int level, String group) {
        CacheBuilder<?> cb = cacheBuilders[level].get(group);
        if (cb instanceof AbstractCacheBuilder) {
            return (CacheBuilder<?>) ((AbstractCacheBuilder<?>) cb).clone();
        } else {
            return cb;
        }
    }
}
