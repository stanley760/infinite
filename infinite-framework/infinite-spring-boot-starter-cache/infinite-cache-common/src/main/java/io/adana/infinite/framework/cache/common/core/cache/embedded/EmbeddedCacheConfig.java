package io.adana.infinite.framework.cache.common.core.cache.embedded;

import io.adana.infinite.framework.cache.common.core.cache.CacheConfig;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-21 10:26
 * @version: 1.0
 */
@Setter
@Getter
public class EmbeddedCacheConfig<K, V> extends CacheConfig<K, V> {

    private Integer limit = CacheConstant.DEFAULT_LOCAL_LIMIT;

}
