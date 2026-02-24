package io.adana.infinite.framework.cache.common.core.support.multi;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-28 15:54
 * @version: 1.0
 */
@Setter
@Getter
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

}
