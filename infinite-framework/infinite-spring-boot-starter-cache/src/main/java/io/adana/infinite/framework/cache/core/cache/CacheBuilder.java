package io.adana.infinite.framework.cache.core.cache;

/**
 * @author stanley
 * @description: build cache method by abstractly.
 * @datetime 2025-05-08 17:17
 * @version: 1.0
 */
public interface CacheBuilder {

    <K, V> Cache<K, V> cache();
}
