package io.adana.infinite.framework.cache.core.support.embedded;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * @author ywb
 * @description:
 * @date 2025-05-21 10:26
 * @version 1.0
 */
@Setter
@Getter
public class EmbeddedCacheConfig<K, V> extends CacheConfig<K, V> {

    private Integer limit = CacheConstant.DEFAULT_LOCAL_LIMIT;

}
