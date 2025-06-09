package io.adana.infinite.framework.cache.jedis.cache;

import io.adana.infinite.framework.cache.common.core.cache.CacheConfig;
import io.adana.infinite.framework.cache.common.core.cache.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.common.core.domain.response.*;
import io.adana.infinite.framework.cache.common.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.jedis.enums.CommandType;
import io.adana.infinite.framework.cache.jedis.executor.JedisCacheCommand;
import io.adana.infinite.framework.cache.jedis.executor.JedisCommandExecutor;
import lombok.extern.slf4j.Slf4j;
import redis.clients.jedis.UnifiedJedis;
import redis.clients.jedis.commands.StringBinaryCommands;
import redis.clients.jedis.providers.ClusterConnectionProvider;
import redis.clients.jedis.util.Pool;

import java.util.Arrays;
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
public class JedisCache<K, V> extends AbstractExternalCache<K, V> {

    private final JedisCacheCommand command;

    public JedisCacheConfig<K, V> config;

    Function<Object, byte[]> valueEncoder;

    Function<byte[], Object> valueDecoder;

    ClusterConnectionProvider provider = null;

    public JedisCache(JedisCacheConfig<K, V> config) {
        super(config);
        this.config = config;
        this.valueDecoder = config.getValueDecoder();
        this.valueEncoder = config.getValueEncoder();
        this.command = new JedisCommandExecutor();
        validateConfig(config);
    }

    private void validateConfig(JedisCacheConfig<K, V> config) {
        if (config.getJedis() == null && config.getJedisPool() == null) {
            throw new CacheConfigException("no jedis");
        }
        if (config.getJedis() != null && config.getJedisPool() != null) {
            throw new CacheConfigException("'jedis' and 'jedisPool' can't set simultaneously");
        }
        if (config.getJedis() != null && config.getJedisSlavePools() != null) {
            throw new CacheConfigException("'jedisSlavePools' should work with 'jedisPool' in RedisCacheConfig");
        }
        if (config.getJedisPool() != null && config.getSlaves() != null) {
            throw new CacheConfigException("'slaves' should work with 'jedis' in RedisCacheConfig");
        }

        validateSlaveConfig(config);
        validateExpireConfig(config);
    }

    private void validateSlaveConfig(JedisCacheConfig<K, V> config) {
        if (config.isReadFromSlave()) {
            if (slaveCount() == 0) {
                throw new CacheConfigException("slaves not config");
            }
            if (config.getSlaveReadWeights() == null) {
                initDefaultWeights();
            } else if (config.getSlaveReadWeights().length != slaveCount()) {
                log.error("length of slaveReadWeights and jedisSlavePools not equals, using default weights");
                initDefaultWeights();
            }
        }
    }

    private int slaveCount() {
        if (config.getSlaves() != null) {
            return config.getSlaves().length;
        }
        if (config.getJedisSlavePools() != null) {
            return config.getJedisSlavePools().length;
        }
        return 0;
    }

    private void initDefaultWeights() {
        int len = slaveCount();
        int[] weights = new int[len];
        Arrays.fill(weights, 100);
        config.setSlaveReadWeights(weights);
    }

    private void validateExpireConfig(JedisCacheConfig<K, V> config) {
        if (config.isExpireAfterAccess()) {
            throw new CacheConfigException("expireAfterAccess is not supported");
        }
    }

    private Object readCommands() {
        return command.getCommands(this, CommandType.READ);
    }


    private Object writeCommands() {
        return command.getCommands(this, CommandType.WRITE);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected CacheGetResp<V> operateGet(K key) {
        try (AutoCloseable commands = (AutoCloseable) readCommands()) {
            byte[] newKey = buildKey(key);
            byte[] bytes = ((StringBinaryCommands) commands).get(newKey);
            if (bytes != null) {
                CacheValueHolder<V> holder = (CacheValueHolder<V>) valueDecoder.apply(bytes);
                if (System.currentTimeMillis() >= holder.getExpireTime()) {
                    return (CacheGetResp<V>) CacheGetResp.EXPIRED_WITHOUT_MSG;
                }
                return new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);
            }
            return (CacheGetResp<V>) CacheGetResp.NOT_EXISTS_WITHOUT_MSG;
        } catch (Exception ex) {
            log.error("The operation of get key: {} have an error:", key, ex);
            return new CacheGetResp<>(ex);
        }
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
    @SuppressWarnings("unchecked")
    public <T> T unwrap(Class<T> clazz) {
        if (UnifiedJedis.class.isAssignableFrom(clazz)) {
            return (T) config.getJedis();
        }
        if (Pool.class.isAssignableFrom(clazz)) {
            return (T) config.getJedisPool();
        }
        throw new IllegalArgumentException(clazz.getName());
    }

    @Override
    public CacheConfig<K, V> config() {
        return this.config;
    }
}
