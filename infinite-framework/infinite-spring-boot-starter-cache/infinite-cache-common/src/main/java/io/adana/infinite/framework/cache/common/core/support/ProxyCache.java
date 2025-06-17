package io.adana.infinite.framework.cache.common.core.support;

/**
 * @author stanley
 * @description: defined ProxyCache interface
 * @datetime 2025-05-21 11:50
 * @version: 1.0
 */
public interface ProxyCache<K, V> extends Cache<K, V> {

    Cache<K, V> getTargetCache();


    @Override
    public default <T> T unwrap(Class<T> clazz) {
        return getTargetCache().unwrap(clazz);
    }
}
