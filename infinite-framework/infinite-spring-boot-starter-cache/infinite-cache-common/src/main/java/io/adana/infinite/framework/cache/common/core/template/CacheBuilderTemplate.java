package io.adana.infinite.framework.cache.common.core.template;

import io.adana.infinite.framework.cache.common.core.builder.AbstractCacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author stanley
 * @description: TODO
 * @datetime 2025-05-21 15:07
 * @version: 1.0
 */
public class CacheBuilderTemplate<K, V> {

    @Getter
    private final boolean penetrationProtect;
    @Getter
    private final List<CacheMonitorInstaller<K, V>> cacheMonitorInstallers = new ArrayList<>();
    private final Map<String, ? extends CacheBuilder<?>>[] cacheBuilders;

    @SafeVarargs
    public CacheBuilderTemplate(boolean penetrationProtect, Map<String, ? extends CacheBuilder<?>>... cacheBuilders) {
        this.penetrationProtect = penetrationProtect;
        this.cacheBuilders = cacheBuilders;
    }

    public CacheBuilder<?> getCacheBuilder(int level, String area) {
        CacheBuilder<?> cb = cacheBuilders[level].get(area);
        if (cb instanceof AbstractCacheBuilder) {
            return (CacheBuilder<?>) ((AbstractCacheBuilder<?>) cb).clone();
        } else {
            return cb;
        }
    }

}
