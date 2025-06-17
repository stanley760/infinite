package io.adana.infinite.framework.cache.redisson.config;

import io.adana.infinite.framework.cache.common.core.support.external.ExternalCacheConfig;
import org.redisson.api.RedissonClient;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-09 16:56
 * @version: 1.0
 */
public class RedissonCacheConfig<K, V> extends ExternalCacheConfig<K, V> {
    private RedissonClient redissonClient;

    public RedissonClient getRedissonClient() {
        return redissonClient;
    }

    public void setRedissonClient(final RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }
}
