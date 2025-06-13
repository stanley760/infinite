package io.adana.infinite.framework.cache.common.core.cache.multi;

import io.adana.infinite.framework.cache.common.core.cache.Cache;
import io.adana.infinite.framework.cache.common.core.cache.CacheConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-28 15:54
 * @version: 1.0
 */
@SuppressWarnings("unchecked")
public class MultiLevelCacheConfig<K, V> extends CacheConfig<K, V> {

    private List<Cache<K, V>> caches = new ArrayList<>();

    private boolean useExpireOfSubCache;

    @Override
    public MultiLevelCacheConfig<K, V> clone() {
        MultiLevelCacheConfig<K, V> copy = (MultiLevelCacheConfig<K, V>) super.clone();
        if (caches != null) {
            copy.caches = new ArrayList<>(this.caches);
        }
        return copy;
    }

    public void setCaches(List<Cache<K, V>> caches) {
        this.caches = caches;
    }

    public List<Cache<K, V>> getCaches() {
        return caches;
    }

    public boolean isUseExpireOfSubCache() {
        return useExpireOfSubCache;
    }

    public void setUseExpireOfSubCache(boolean useExpireOfSubCache) {
        this.useExpireOfSubCache = useExpireOfSubCache;
    }
}
