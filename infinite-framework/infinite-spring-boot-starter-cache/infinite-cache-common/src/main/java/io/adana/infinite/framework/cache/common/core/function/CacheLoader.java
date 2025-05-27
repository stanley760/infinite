package io.adana.infinite.framework.cache.common.core.function;

import io.adana.infinite.framework.cache.common.core.exception.CacheInvokeException;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-20 17:20
 * @version: 1.0
 */
@FunctionalInterface
public interface CacheLoader<K, V> extends Function<K ,V> {

    V load(K key) throws Throwable;

    default Map<? extends K, ? extends V> loadAll(Set<? extends K> keys) throws Throwable {
        Map<K, V> map = new HashMap<>();
        for (K k : keys) {
            map.put(k, load(k));
        }
        return map;
    }

    @Override
    default V apply(K key) {
        try {
            return load(key);
        } catch (Throwable e){
            throw new CacheInvokeException(e.getMessage(), e);
        }
    }

    default boolean banCacheUpdate() {
        return false;
    }
}
