package io.adana.infinite.framework.cache.common.core.builder;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;

import java.util.function.Function;

/**
 * @author stanley
 * @description: build cache method by abstractly.
 * @datetime 2025-05-08 17:17
 * @version: 1.0
 */
public interface CacheBuilder<T extends CacheBuilder<T>> {

    <K, V> Cache<K, V> buildCache();

    T buildFunc(Function<CacheConfig, Cache> buildFunc);
}
