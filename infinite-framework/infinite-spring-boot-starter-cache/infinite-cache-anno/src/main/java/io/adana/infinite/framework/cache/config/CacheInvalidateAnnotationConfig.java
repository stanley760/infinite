package io.adana.infinite.framework.cache.config;

import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @description:
 * @date 2025-06-18 16:21
 * @version 1.0
 */
@Setter
@Getter
public class CacheInvalidateAnnotationConfig<K, V> extends CacheAnnotationConfig<K, V> {

    private boolean multi;

}
