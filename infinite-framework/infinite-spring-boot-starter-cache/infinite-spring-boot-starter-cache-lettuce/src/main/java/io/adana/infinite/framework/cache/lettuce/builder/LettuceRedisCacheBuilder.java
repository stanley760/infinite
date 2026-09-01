package io.adana.infinite.framework.cache.lettuce.builder;

import io.adana.infinite.framework.cache.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.lettuce.cache.LettuceRedisCache;
import io.adana.infinite.framework.cache.lettuce.cache.LettuceRedisCacheConfig;
import io.adana.infinite.framework.cache.lettuce.manager.LettuceRedisBroadcastManager;
import io.adana.infinite.framework.cache.lettuce.manager.LettuceRedisConnectionManager;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.api.StatefulConnection;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/01/05 15:25
 */
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class LettuceRedisCacheBuilder extends ExternalCacheBuilder<LettuceRedisCacheBuilder> {

    public LettuceRedisCacheBuilder() {
        buildFunc((c) -> new LettuceRedisCache<>((LettuceRedisCacheConfig<?, ?>) c));
    }

    public static LettuceRedisCacheBuilder newBuilder() {
        return new LettuceRedisCacheBuilder();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <K, V> LettuceRedisCacheConfig<K, V> getConfig() {
        if (this.config == null) {
            this.config = new LettuceRedisCacheConfig<>();
        }
        return (LettuceRedisCacheConfig<K, V>) this.config;
    }

    @Override
    public boolean supportBroadcast() {
        return true;
    }

    @Override
    public <K, V> BroadcastManager<K, V> createBroadcastManager(CacheManager<K, V> cacheManager) {
        LettuceRedisCacheConfig<K, V> clone = (LettuceRedisCacheConfig<K, V>) getConfig().clone();
        return new LettuceRedisBroadcastManager<>(cacheManager, clone);
    }

    public LettuceRedisCacheBuilder redisClient(AbstractRedisClient client) {
        getConfig().setRedisClient(client);
        return self();
    }

    public void setRedisClient(AbstractRedisClient client) {
        getConfig().setRedisClient(client);
    }

    public <K, V> LettuceRedisCacheBuilder connection(StatefulConnection<K, V> connection) {
        this.<K, V>getConfig().setConnection(connection);
        return self();
    }

    public <K, V> void setConnection(StatefulConnection<K, V> connection) {
        this.<K, V>getConfig().setConnection(connection);
    }

    public <K, V> LettuceRedisCacheBuilder pubSubConnection(
            StatefulRedisPubSubConnection<K, V> connection) {
        this.<K, V>getConfig().setPubSubConnection(connection);
        return self();
    }

    public <K, V> void setPubSubConnection(StatefulRedisPubSubConnection<K, V> connection) {
        this.<K, V>getConfig().setPubSubConnection(connection);
    }

    public LettuceRedisCacheBuilder connectionManager(LettuceRedisConnectionManager manager) {
        getConfig().setManager(manager);
        return self();
    }

    public void setConnectionManager(LettuceRedisConnectionManager manager) {
        getConfig().setManager(manager);
    }

    public LettuceRedisCacheBuilder asyncResultTimeoutInMillis(long timeoutInMillis) {
        getConfig().setAsyncResultTimeoutInMillis(timeoutInMillis);
        return self();
    }

    public void setAsyncResultTimeoutInMillis(long timeoutInMillis) {
        getConfig().setAsyncResultTimeoutInMillis(timeoutInMillis);
    }
}
