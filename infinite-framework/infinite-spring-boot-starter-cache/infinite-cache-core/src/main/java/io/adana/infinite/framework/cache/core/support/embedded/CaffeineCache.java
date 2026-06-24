package io.adana.infinite.framework.cache.core.support.embedded;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import io.adana.infinite.framework.cache.core.domain.response.CacheValueHolder;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description: the operation of which is caffeine
 * @date 2025-05-12 15:44
 * @version 1.0
 */
public class CaffeineCache<K, V> extends AbstractEmbeddedCache<K, V> {

    private com.github.benmanes.caffeine.cache.Cache<Object, CacheValueHolder<V>> cache;

    public CaffeineCache(EmbeddedCacheConfig<K, V> config) {
        super(config);
        initCache();
    }

    private void initCache() {
        Caffeine<Object, Object> builder = Caffeine.newBuilder();
        builder.maximumSize(config.getLimit());
        final boolean isExpireAfterAccess = config.isExpireAfterAccess();
        final long expireAfterAccess = config.getExpireAfterAccessIn();
        builder.expireAfter(
                new Expiry<Object, CacheValueHolder<?>>() {
                    private long getRestTimeInNanos(CacheValueHolder<?> value) {
                        long now = System.currentTimeMillis();
                        long ttl = value.getExpireTime() - now;
                        if (isExpireAfterAccess) {
                            ttl = Math.min(ttl, expireAfterAccess);
                        }
                        return TimeUnit.MILLISECONDS.toNanos(ttl);
                    }

                    @Override
                    public long expireAfterCreate(
                            Object key, CacheValueHolder value, long currentTime) {
                        return getRestTimeInNanos(value);
                    }

                    @Override
                    public long expireAfterUpdate(
                            Object key,
                            CacheValueHolder value,
                            long currentTime,
                            long currentDuration) {
                        return currentDuration;
                    }

                    @Override
                    public long expireAfterRead(
                            Object key,
                            CacheValueHolder value,
                            long currentTime,
                            long currentDuration) {
                        return getRestTimeInNanos(value);
                    }
                });

        cache = builder.build();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T unwrap(Class<T> clazz) {
        if (clazz.equals(com.github.benmanes.caffeine.cache.Cache.class)) {
            return (T) cache;
        }
        throw new IllegalArgumentException(clazz.getName());
    }

    @Override
    protected CacheValueHolder<V> getValueHolder(Object key) {
        return cache.getIfPresent(key);
    }

    @Override
    protected Map<Object, CacheValueHolder<V>> getValueHolders(Collection<Object> keys) {
        return cache.getAllPresent(keys);
    }

    @Override
    protected void putValueHolder(Object key, CacheValueHolder<V> valueHolder) {
        cache.put(key, valueHolder);
    }

    @Override
    protected void putAllValueHolders(Map<Object, CacheValueHolder<V>> map) {
        cache.putAll(map);
    }

    @Override
    protected boolean evictValueHolder(Object key) {
        return cache.asMap().remove(key) != null;
    }

    @Override
    protected void evictAllValueHolders(Collection<Object> keys) {
        cache.invalidateAll(keys);
    }

    @Override
    protected boolean putIfAbsentValueHolder(Object key, CacheValueHolder<V> valueHolder) {
        return cache.asMap().putIfAbsent(key, valueHolder) == null;
    }
}
