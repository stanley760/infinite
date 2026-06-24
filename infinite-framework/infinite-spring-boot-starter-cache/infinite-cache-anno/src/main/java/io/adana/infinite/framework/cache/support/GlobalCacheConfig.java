package io.adana.infinite.framework.cache.support;

import io.adana.infinite.framework.cache.core.builder.CacheBuilder;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @description:
 * @date 2025-06-13 16:21
 * @version 1.0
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

    public GlobalCacheConfig() {}
}
