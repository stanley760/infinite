package io.adana.infinite.framework.cache.common.core.template;

import io.adana.infinite.framework.cache.common.core.builder.AbstractCacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;

import java.util.List;
import java.util.Map;

/**
 * @author stanley
 * @description: TODO
 * @datetime 2025-05-21 15:07
 * @version: 1.0
 */
public record CacheBuilderTemplate(boolean penetrationProtect, List<CacheMonitorInstaller> cacheMonitorInstallers,
                                   Map<String, CacheBuilder<?>>... cacheBuilders) {

    public CacheBuilder<?> getCacheBuilder(int level, String group) {
        CacheBuilder<?> cb = cacheBuilders[level].get(group);
        if (cb instanceof AbstractCacheBuilder) {
            return (CacheBuilder<?>) ((AbstractCacheBuilder<?>) cb).clone();
        } else {
            return cb;
        }
    }
}
