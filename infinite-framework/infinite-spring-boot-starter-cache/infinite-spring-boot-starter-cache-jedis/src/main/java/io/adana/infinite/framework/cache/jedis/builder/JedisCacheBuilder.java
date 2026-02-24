package io.adana.infinite.framework.cache.jedis.builder;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheConfig;
import io.adana.infinite.framework.cache.common.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.common.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.jedis.cache.JedisCache;
import io.adana.infinite.framework.cache.jedis.cache.JedisCacheConfig;
import io.adana.infinite.framework.cache.jedis.manager.JedisBroadcastManager;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.util.Pool;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-11 9:29
 * @version: 1.0
 */
public class JedisCacheBuilder extends ExternalCacheBuilder<JedisCacheBuilder> {

    public static JedisCacheBuilder newBuilder() {
        return new JedisCacheBuilder();
    }

    public JedisCacheBuilder() {
        buildFunc((c) -> new JedisCache<>((JedisCacheConfig<?, ?>) c));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <K, V> JedisCacheConfig<K, V> getConfig() {
        if (config == null) {
            config = new JedisCacheConfig<>();
        }
        return (JedisCacheConfig<K, V>) config;
    }

    @Override
    public boolean supportBroadcast() {
        return true;
    }

    @Override
    public <K, V> BroadcastManager<K, V> createBroadcastManager(CacheManager<K, V> cacheManager) {
        CacheConfig<K, V> c = getConfig().clone();
        return new JedisBroadcastManager<K, V>(cacheManager, (JedisCacheConfig) c);
    }

    public JedisCacheBuilder jedisPool(Pool<Jedis> pool) {
        getConfig().setJedisPool(pool);
        return self();
    }

    public void setJedisPool(Pool<Jedis> jedisPool) {
        getConfig().setJedisPool(jedisPool);
    }

    public JedisCacheBuilder jedis(UnifiedJedis jedis) {
        getConfig().setJedis(jedis);
        return self();
    }

    public void setJedis(UnifiedJedis jedis) {
        getConfig().setJedis(jedis);
    }

    public JedisCacheBuilder readFromSlave(boolean readFromSlave) {
        getConfig().setReadFromSlave(readFromSlave);
        return self();
    }

    public void setReadFromSlave(boolean readFromSlave) {
        getConfig().setReadFromSlave(readFromSlave);
    }

    @SafeVarargs
    public final JedisCacheBuilder jedisSlavePools(Pool<Jedis>... jedisSlavePools) {
        getConfig().setJedisSlavePools(jedisSlavePools);
        return self();
    }

    @SafeVarargs
    public final void setJedisSlavePools(Pool<Jedis>... jedisSlavePools) {
        getConfig().setJedisSlavePools(jedisSlavePools);
    }

    public JedisCacheBuilder slaves(UnifiedJedis... slaves) {
        getConfig().setSlaves(slaves);
        return self();
    }

    public void setSlaves(UnifiedJedis... slaves) {
        getConfig().setSlaves(slaves);
    }

    public JedisCacheBuilder slaveReadWeights(int... slaveReadWeights) {
        getConfig().setSlaveReadWeights(slaveReadWeights);
        return self();
    }

    public void setSlaveReadWeights(int... slaveReadWeights) {
        getConfig().setSlaveReadWeights(slaveReadWeights);
    }
}
