package io.adana.infinite.framework.cache.redisson.cache;

import io.adana.infinite.framework.cache.common.core.cache.CacheConfig;
import io.adana.infinite.framework.cache.common.core.cache.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.common.core.domain.response.MultiGetResp;
import org.redisson.api.RedissonClient;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/04 11:14
 **/
public class RedissonCache<K, V> extends AbstractExternalCache<K, V> {

    private final RedissonClient redisson;

    private final Function<Object, byte[]> keySerializer;
    private final Function<byte[], Object> valueSerializer;

    @Override
    protected CacheGetResp<V> operateGet(K key) {
        return null;
    }

    @Override
    protected MultiGetResp<K, V> operateGetAll(Set<? extends K> keys) {
        return null;
    }

    @Override
    protected CacheResp operatePut(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        return null;
    }

    @Override
    protected CacheResp operatePutIfAbsent(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        return null;
    }

    @Override
    protected CacheResp operatePutAll(Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        return null;
    }

    @Override
    protected CacheResp operateEvict(K key) {
        return null;
    }

    @Override
    protected CacheResp operateEvictAll(Set<? extends K> keys) {
        return null;
    }

    @Override
    public <T> T unwrap(Class<T> clazz) {
        return null;
    }

    @Override
    public CacheConfig<K, V> config() {
        return null;
    }
}
