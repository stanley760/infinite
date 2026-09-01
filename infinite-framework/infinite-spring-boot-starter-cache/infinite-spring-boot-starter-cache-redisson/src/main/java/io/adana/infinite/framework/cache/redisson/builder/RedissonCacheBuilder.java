package io.adana.infinite.framework.cache.redisson.builder;

import io.adana.infinite.framework.cache.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.redisson.cache.RedissonCache;
import io.adana.infinite.framework.cache.redisson.config.RedissonCacheConfig;
import io.adana.infinite.framework.cache.redisson.manager.RedissonBroadcastManager;
import org.redisson.api.RedissonClient;

/**
 * redisson-cache builder
 *
 * @author stanley
 * @version v1.0
 * @date 2026/03/16 15:47
 */
@SuppressWarnings("unchecked")
public class RedissonCacheBuilder extends ExternalCacheBuilder<RedissonCacheBuilder> {

    public RedissonCacheBuilder() {
        buildFunc((c) -> new RedissonCache<>((RedissonCacheConfig<?, ?>) c));
    }

    public static RedissonCacheBuilder newBuilder() {
        return new RedissonCacheBuilder();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <K, V> RedissonCacheConfig<K, V> getConfig() {
        if (this.config == null) {
            this.config = new RedissonCacheConfig<>();
        }
        return (RedissonCacheConfig<K, V>) this.config;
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
