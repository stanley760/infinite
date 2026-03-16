package io.adana.infinite.framework.cache.redisson.builder;

import io.adana.infinite.framework.cache.common.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.common.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.redisson.cache.RedissonCache;
import io.adana.infinite.framework.cache.redisson.config.RedissonCacheConfig;
import io.adana.infinite.framework.cache.redisson.manager.RedissonBroadcastManager;
import org.redisson.api.RedissonClient;

import java.util.Optional;

/**
 * @author stanley
 * @version v1.0
 * @description redisson-cache builder
 * @date 2026/03/16 15:47
 **/
@SuppressWarnings("unchecked")
public class RedissonCacheBuilder extends ExternalCacheBuilder<RedissonCacheBuilder> {

    public RedissonCacheBuilder() {
        buildFunc((c) -> new RedissonCache<>((RedissonCacheConfig<?, ?>) c));
    }

    public static RedissonCacheBuilder newBuilder() {
        return new RedissonCacheBuilder();
    }

    @Override
    public <K, V> RedissonCacheConfig<K, V> getConfig() {

        return Optional.ofNullable((RedissonCacheConfig<K, V>) this.config).orElseGet(RedissonCacheConfig::new);
    }

    @Override
    public boolean supportBroadcast() {
        return true;
    }

    @Override
    public <K, V> BroadcastManager<K, V> createBroadcastManager(CacheManager<K, V> cacheManager) {
        return new RedissonBroadcastManager<>(cacheManager, getConfig());
    }

    public RedissonCacheBuilder redissonClient(final RedissonClient client) {
        this.getConfig().setRedissonClient(client);
        return self();
    }
}
