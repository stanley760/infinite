package io.adana.infinite.framework.cache.jedis.cache;

import io.adana.infinite.framework.cache.common.core.support.external.ExternalCacheConfig;
import lombok.Getter;
import lombok.Setter;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.util.Pool;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-05 10:30
 * @version: 1.0
 */
@Getter
@Setter
public class JedisCacheConfig<K, V> extends ExternalCacheConfig<K, V> {

    private Pool<Jedis> jedisPool;

    private Pool<Jedis>[] jedisSlavePools;

    private UnifiedJedis jedis;

    private UnifiedJedis[] slaves;

    private boolean readFromSlave;

    private int[] slaveReadWeights;
}
