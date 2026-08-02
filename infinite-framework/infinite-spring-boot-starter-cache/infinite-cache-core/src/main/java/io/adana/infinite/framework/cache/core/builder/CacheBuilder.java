package io.adana.infinite.framework.cache.core.builder;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.support.Cache;
import java.util.function.Function;

/**
 * build cache method by abstractly.
 *
 * @author stanley
 * @date 2025-05-08 17:17
 * @version 1.0
 */
public interface CacheBuilder<T extends CacheBuilder<T>> {

    <K, V> Cache<K, V> buildCache();

    T buildFunc(Function<CacheConfig, Cache> buildFunc);
}
