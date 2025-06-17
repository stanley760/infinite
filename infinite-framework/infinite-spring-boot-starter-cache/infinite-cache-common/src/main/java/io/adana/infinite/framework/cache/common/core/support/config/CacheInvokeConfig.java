package io.adana.infinite.framework.cache.common.core.support.config;

import lombok.Getter;
import lombok.Setter;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-17 11:24
 * @version: 1.0
 */
@Getter
@Setter
public class CacheInvokeConfig<K, V> {

    private CacheExtendAnnotationConfig<K, V>  cacheExtendAnnotationConfig;



    private boolean enableCacheContext;


}
