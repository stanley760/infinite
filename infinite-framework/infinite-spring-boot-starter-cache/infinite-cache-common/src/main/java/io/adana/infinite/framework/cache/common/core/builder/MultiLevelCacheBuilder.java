package io.adana.infinite.framework.cache.common.core.builder;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.common.core.support.multi.MultiLevelCacheConfig;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-13 9:41
 * @version: 1.0
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class MultiLevelCacheBuilder extends AbstractCacheBuilder<MultiLevelCacheBuilder> {

    public static MultiLevelCacheBuilder createMultiLevelCacheBuilder() {
        return new MultiLevelCacheBuilder();
    }

    public MultiLevelCacheBuilder() {
        buildFunc(config -> new MultiLevelCache((MultiLevelCacheConfig) config));
    }

    @Override
    public <K, V> MultiLevelCacheConfig<K, V> getConfig() {
        if (config == null) {
            config = new MultiLevelCacheConfig<K, V>();
        }
        return (MultiLevelCacheConfig<K, V>) config;
    }
    public MultiLevelCacheBuilder addCache(Cache... caches) {
        for (Cache c : caches) {
            getConfig().getCaches().add(c);
        }
        return self();
    }

    public <K, V> void setCaches(List<Cache<Object, Object>> caches) {
        getConfig().setCaches(caches);
    }

    public MultiLevelCacheBuilder useExpireOfSubCache(boolean useExpireOfSubCache) {
        getConfig().setUseExpireOfSubCache(useExpireOfSubCache);
        return self();
    }

    public void setUseExpireOfSubCache(boolean useExpireOfSubCache) {
        getConfig().setUseExpireOfSubCache(useExpireOfSubCache);
    }

    @Override
    public MultiLevelCacheBuilder keyConvertor(Function<Object, Object> keyConvertor) {
        throw new UnsupportedOperationException("MultiLevelCache do not need a key convertor");
    }

    @Override
    public void setKeyConvertor(Function<Object, Object> keyConvertor) {
        throw new UnsupportedOperationException("MultiLevelCache do not need a key convertor");
    }

    @Override
    public MultiLevelCacheBuilder expireAfterAccess(long defaultExpire, TimeUnit timeUnit) {
        throw new UnsupportedOperationException("MultiLevelCache do not support expireAfterAccess");
    }

    @Override
    public void setExpireAfterAccessIn(long expireAfterAccessIn) {
        throw new UnsupportedOperationException("MultiLevelCache do not support expireAfterAccess");
    }
}
