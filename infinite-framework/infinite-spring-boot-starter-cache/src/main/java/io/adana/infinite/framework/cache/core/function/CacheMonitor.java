package io.adana.infinite.framework.cache.core.function;

import io.adana.infinite.framework.cache.core.event.CacheEvent;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 9:54
 * @version: 1.0
 */
@FunctionalInterface
public interface CacheMonitor {

    <K, V> void afterOperation(CacheEvent<K, V> event);

}
