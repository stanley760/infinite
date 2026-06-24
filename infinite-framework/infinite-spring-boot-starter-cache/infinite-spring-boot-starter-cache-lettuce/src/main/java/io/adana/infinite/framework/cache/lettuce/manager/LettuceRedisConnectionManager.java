package io.adana.infinite.framework.cache.lettuce.manager;

import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.exception.CacheException;
import io.adana.infinite.framework.cache.lettuce.codec.LettuceRedisCacheCodec;
import io.adana.infinite.framework.cache.lettuce.domain.LettuceObjects;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulConnection;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.cluster.RedisClusterClient;
import io.lettuce.core.cluster.api.StatefulRedisClusterConnection;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/01/05 15:30
 */
public class LettuceRedisConnectionManager<K, V> {

    private static final LettuceRedisConnectionManager<?, ?> CONNECTION_MANAGER =
            new LettuceRedisConnectionManager<>();

    private final Map<AbstractRedisClient, LettuceObjects<K, V>> map =
            Collections.synchronizedMap(new WeakHashMap<>());

    private LettuceRedisConnectionManager() {}

    @SuppressWarnings("unchecked")
    public static <K, V> LettuceRedisConnectionManager<K, V> defaultManager() {
        return (LettuceRedisConnectionManager<K, V>) CONNECTION_MANAGER;
    }

    private LettuceObjects<K, V> getLettuceObjectsFromMap(AbstractRedisClient redisClient) {
        LettuceObjects<K, V> lo = map.get(redisClient);
        if (lo == null) {
            throw new CacheException("LettuceObjects is not initialized");
        }
        return lo;
    }

    public void init(AbstractRedisClient redisClient, StatefulConnection<K, V> connection) {
        map.computeIfAbsent(
                redisClient,
                key -> {
                    LettuceObjects<K, V> lo = new LettuceObjects<>();
                    lo.setConnection(connection);
                    return lo;
                });
    }

    public StatefulConnection<K, V> connection(AbstractRedisClient redisClient) {
        LettuceObjects<K, V> lo = getLettuceObjectsFromMap(redisClient);
        if (lo.getConnection() == null) {
            if (redisClient instanceof RedisClient) {
                lo.setConnection(
                        ((RedisClient) redisClient).connect(new LettuceRedisCacheCodec<>()));
            } else if (redisClient instanceof RedisClusterClient) {
                lo.setConnection(
                        ((RedisClusterClient) redisClient).connect(new LettuceRedisCacheCodec<>()));
            } else {
                throw new CacheConfigException(
                        "type " + redisClient.getClass() + " is not supported");
            }
        }
        return lo.getConnection();
    }

    public Object commands(AbstractRedisClient redisClient) {
        connection(redisClient);
        LettuceObjects<K, V> lo = getLettuceObjectsFromMap(redisClient);
        if (lo.getCommands() == null) {
            if (lo.getConnection() instanceof StatefulRedisConnection) {
                lo.setCommands(((StatefulRedisConnection<K, V>) lo.getConnection()).sync());
            } else if (lo.getConnection() instanceof StatefulRedisClusterConnection) {
                lo.setCommands(((StatefulRedisClusterConnection<K, V>) lo.getConnection()).sync());
            } else {
                throw new CacheConfigException(
                        "type " + lo.getConnection().getClass() + " is not supported");
            }
        }
        return lo.getCommands();
    }

    public Object asyncCommands(AbstractRedisClient redisClient) {
        connection(redisClient);
        LettuceObjects<K, V> lo = getLettuceObjectsFromMap(redisClient);
        if (lo.getAsyncCommands() == null) {
            if (lo.getConnection() instanceof StatefulRedisConnection) {
                lo.setAsyncCommands(((StatefulRedisConnection<K, V>) lo.getConnection()).async());
            } else if (lo.getConnection() instanceof StatefulRedisClusterConnection) {
                lo.setAsyncCommands(
                        ((StatefulRedisClusterConnection<K, V>) lo.getConnection()).async());
            } else {
                throw new CacheConfigException(
                        "type " + lo.getConnection().getClass() + " is not supported");
            }
        }
        return lo.getAsyncCommands();
    }

    public Object reactiveCommands(AbstractRedisClient redisClient) {
        connection(redisClient);
        LettuceObjects<K, V> lo = getLettuceObjectsFromMap(redisClient);
        if (lo.getReactiveCommands() == null) {
            if (lo.getConnection() instanceof StatefulRedisConnection) {
                lo.setReactiveCommands(
                        ((StatefulRedisConnection<K, V>) lo.getConnection()).reactive());
            } else if (lo.getConnection() instanceof StatefulRedisClusterConnection) {
                lo.setReactiveCommands(
                        ((StatefulRedisClusterConnection<K, V>) lo.getConnection()).reactive());
            } else {
                throw new CacheConfigException(
                        "type " + lo.getConnection().getClass() + " is not supported");
            }
        }
        return lo.getReactiveCommands();
    }

    public void removeAndClose(AbstractRedisClient redisClient) {
        LettuceObjects<K, V> lo = (LettuceObjects<K, V>) map.remove(redisClient);
        if (lo == null) {
            return;
        }
        if (lo.getConnection() != null) {
            lo.getConnection().close();
        }
        redisClient.shutdown();
    }
}
