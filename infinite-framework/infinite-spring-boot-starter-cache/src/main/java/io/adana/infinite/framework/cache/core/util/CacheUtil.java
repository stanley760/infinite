package io.adana.infinite.framework.cache.core.util;

import io.adana.infinite.framework.cache.core.cache.AbstractCache;
import io.adana.infinite.framework.cache.core.cache.Cache;
import io.adana.infinite.framework.cache.core.cache.ProxyCache;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 17:00
 * @version: 1.0
 */
public class CacheUtil {

    public static <K, V> AbstractCache<K, V> getAbstractCache(Cache<K, V> c) {
        while (c instanceof ProxyCache) {
            c = ((ProxyCache<K, V>) c).getTargetCache();
        }
        return (AbstractCache<K, V>) c;
    }
}
