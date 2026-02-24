package io.adana.infinite.framework.cache.common.config.init;

import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import lombok.Getter;
import lombok.Setter;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-11 8:51
 * @version: 1.0
 */
@Getter
@Setter
public class AutoConfigureBeans<T extends CacheBuilder<T>> {

    private Map<String, CacheBuilder<T>> localCacheBuilders = new HashMap<>();

    private Map<String, CacheBuilder<T>> remoteCacheBuilders = new HashMap<>();

    private Map<String, Object> customContainer = Collections.synchronizedMap(new HashMap<>());
}
