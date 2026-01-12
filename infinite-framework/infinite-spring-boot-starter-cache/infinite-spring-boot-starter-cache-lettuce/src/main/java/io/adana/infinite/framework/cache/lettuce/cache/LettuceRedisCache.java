package io.adana.infinite.framework.cache.lettuce.cache;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.common.core.domain.response.MultiGetResp;
import io.adana.infinite.framework.cache.common.core.support.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.common.core.support.external.ExternalCacheConfig;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-14 10:29
 * @version: 1.0
 */
@Slf4j
public class LettuceRedisCache<K, V> extends AbstractExternalCache<K, V> {

    private final LettuceRedisCacheConfig<K, V> config;

    private final Function<Object, byte[]> valueEncoder;

    private final Function<byte[], Object> valueDecoder;

    public LettuceRedisCache(ExternalCacheConfig<K, V> config) {
        super(config);
        this.config = config;
        
    }


    @Override
    public <T> T unwrap(Class<T> clazz) {
        return null;
    }

    @Override
    public Object evalLuaScript(String script, K key, Object... args) {
        return null;
    }

    @Override
    public CacheConfig<K, V> config() {
        return config;
    }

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
}
