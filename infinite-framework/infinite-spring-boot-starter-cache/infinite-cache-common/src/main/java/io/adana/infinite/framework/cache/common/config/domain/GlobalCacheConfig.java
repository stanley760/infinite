package io.adana.infinite.framework.cache.common.config.domain;

import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-13 16:21
 * @version: 1.0
 */
@Getter
@Setter
public class GlobalCacheConfig<T extends CacheBuilder<T>> {

    private String[] hiddenPackages;
    protected int statIntervalMinutes;


    private boolean penetrationProtect = false;
    private boolean enableMethodCache = true;

    private Map<String, CacheBuilder<T>> localCacheBuilders;
    private Map<String, CacheBuilder<T>> remoteCacheBuilders;

    public GlobalCacheConfig() {
    }

}
