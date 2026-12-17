package io.adana.infinite.framework.cache.springdata.cache;

import io.adana.infinite.framework.cache.core.domain.response.*;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.support.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.springdata.config.RedisSpringDataCacheConfig;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.*;
import org.springframework.data.redis.core.types.Expiration;

/**
 * @author stanley
 * @description:
 * @date 2025-05-14 10:29
 * @version 1.0
 */
@Slf4j
@SuppressWarnings("unchecked")
public class RedisSpringDataCache<K, V> extends AbstractExternalCache<K, V> {

    private final RedisConnectionFactory connectionFactory;
    private final RedisSpringDataCacheConfig<K, V> config;

    private final Function<Object, byte[]> valueEncoder;
    private final Function<byte[], Object> valueDecoder;

    public RedisSpringDataCache(RedisSpringDataCacheConfig<K, V> config) {
        super(config);
        this.connectionFactory = config.getConnectionFactory();
        if (connectionFactory == null) {
            throw new CacheConfigException("connectionFactory is required");
        }
        this.config = config;
        this.valueEncoder = config.getValueEncoder();
        this.valueDecoder = config.getValueDecoder();
    }

    private void closeConnection(RedisConnection connection) {
        try {
            if (connection != null) {
                connection.close();
            }
        } catch (Exception ex) {
            log.error(
                    "RedisConnection close fail: {}, {}", ex.getMessage(), ex.getClass().getName());
        }
    }

    @Override
    protected CacheGetResp<V> operateGet(K key) {
        RedisConnection con = null;
        try {
            con = connectionFactory.getConnection();
            byte[] newKey = buildKey(key);
            RedisStringCommands commands = con.stringCommands();
            byte[] resultBytes = commands.get(newKey);
            if (resultBytes != null) {
                CacheValueHolder<V> holder = (CacheValueHolder<V>) valueDecoder.apply(resultBytes);
                if (System.currentTimeMillis() >= holder.getExpireTime()) {
                    return CacheGetResp.notExists();
                }
                return new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);
            } else {
                return CacheGetResp.notExists();
            }
        } catch (Exception ex) {
            log.error("GET the key {} , error:", key, ex);
            return new CacheGetResp<>(ex);
        } finally {
            closeConnection(con);
        }
    }

    @Override
    protected MultiGetResp<K, V> operateGetAll(Set<? extends K> keys) {
        RedisConnection con = null;
        try {
            con = connectionFactory.getConnection();

            ArrayList<K> keyList = new ArrayList<>(keys);
            byte[][] newKeys = keyList.stream().map(this::buildKey).toArray(byte[][]::new);
            RedisStringCommands commands = con.stringCommands();
            Map<K, CacheGetResp<V>> resultMap = new HashMap<>();
            if (newKeys.length > 0) {
                List<byte[]> mgetResults = commands.mGet(newKeys);
                for (int i = 0; i < Objects.requireNonNull(mgetResults).size(); i++) {
                    Object value = mgetResults.get(i);
                    K key = keyList.get(i);
                    if (value != null) {
                        CacheValueHolder<V> holder =
                                (CacheValueHolder<V>) valueDecoder.apply((byte[]) value);
                        if (System.currentTimeMillis() >= holder.getExpireTime()) {
                            resultMap.put(key, CacheGetResp.expired());
                        } else {
                            CacheGetResp<V> r =
                                    new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);
                            resultMap.put(key, r);
                        }
                    } else {
                        resultMap.put(key, CacheGetResp.notExists());
                    }
                }
            }
            return new MultiGetResp<>(CacheRespCode.SUCCESS, null, resultMap);
        } catch (Exception ex) {
            log.error("GET_ALL keys({}) and error is ", keys.size(), ex);
            return new MultiGetResp<>(ex);
        } finally {
            closeConnection(con);
        }
    }

    @Override
    protected CacheResp operatePut(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        RedisConnection con = null;
        try {
            con = connectionFactory.getConnection();
            RedisStringCommands commands = con.stringCommands();
            CacheValueHolder<V> holder =
                    new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
            byte[] keyBytes = buildKey(key);
            byte[] valueBytes = valueEncoder.apply(holder);
            Boolean result =
                    commands.pSetEx(keyBytes, timeUnit.toMillis(expireAfterWrite), valueBytes);
            if (Boolean.TRUE.equals(result)) {
                return CacheGetResp.SUCCESS_WITHOUT_MSG;
            } else {
                return new CacheGetResp<>(CacheRespCode.FAIL, "result:" + result, null);
            }
        } catch (Exception ex) {
            log.error("PUT the key {}, error: ", key, ex);
            return new CacheGetResp<>(ex);
        } finally {
            closeConnection(con);
        }
    }

    @Override
    protected CacheResp operatePutIfAbsent(
            K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        RedisConnection con = null;
        try {
            con = connectionFactory.getConnection();
            CacheValueHolder<V> holder =
                    new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
            byte[] newKey = buildKey(key);
            RedisStringCommands commands = con.stringCommands();
            Boolean result =
                    commands.set(
                            newKey,
                            valueEncoder.apply(holder),
                            Expiration.from(expireAfterWrite, timeUnit),
                            RedisStringCommands.SetOption.ifAbsent());
            if (Boolean.TRUE.equals(result)) {
                return CacheResp.SUCCESS_WITHOUT_MSG;
            } /* else if (result == null) {
                  return CacheResult.EXISTS_WITHOUT_MSG;
              } */ else {
                return CacheResp.EXISTS_WITHOUT_MSG;
            }
        } catch (Exception ex) {
            log.error("PutIfAbsent which key is {}， error: ", key, ex);
            return new CacheResp(ex);
        } finally {
            closeConnection(con);
        }
    }

    @Override
    protected CacheResp operatePutAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        RedisConnection con = null;
        try {
            con = connectionFactory.getConnection();
            RedisStringCommands commands = con.stringCommands();
            int failCount = 0;
            for (Map.Entry<? extends K, ? extends V> en : map.entrySet()) {
                CacheValueHolder<V> holder =
                        new CacheValueHolder<>(en.getValue(), timeUnit.toMillis(expireAfterWrite));
                Boolean result =
                        commands.pSetEx(
                                buildKey(en.getKey()),
                                timeUnit.toMillis(expireAfterWrite),
                                valueEncoder.apply(holder));
                if (!Boolean.TRUE.equals(result)) {
                    failCount++;
                }
            }
            return failCount == 0
                    ? CacheResp.SUCCESS_WITHOUT_MSG
                    : failCount == map.size()
                            ? CacheResp.FAIL_WITHOUT_MSG
                            : CacheResp.PART_SUCCESS_WITHOUT_MSG;
        } catch (Exception ex) {
            log.error("the operation of putAll map({})", map.size(), ex);
            return new CacheResp(ex);
        } finally {
            closeConnection(con);
        }
    }

    @Override
    protected CacheResp operateEvict(K key) {
        RedisConnection con = null;
        try {
            con = connectionFactory.getConnection();
            RedisKeyCommands redisKeyCommands = con.keyCommands();
            byte[] keyBytes = buildKey(key);
            Long result = redisKeyCommands.del(keyBytes);
            if (result == null) {
                return new CacheResp(CacheRespCode.FAIL, "result is null");
            } else if (result == 1) {
                return CacheResp.SUCCESS_WITHOUT_MSG;
            } else if (result == 0) {
                return new CacheResp(CacheRespCode.NOT_EXISTS, null);
            } else {
                return CacheResp.FAIL_WITHOUT_MSG;
            }
        } catch (Exception ex) {
            log.error("REMOVE the key:{}, error:", key, ex);
            return new CacheResp(ex);
        } finally {
            closeConnection(con);
        }
    }

    @Override
    protected CacheResp operateEvictAll(Set<? extends K> keys) {
        RedisConnection con = null;
        try {
            con = connectionFactory.getConnection();
            RedisKeyCommands redisKeyCommands = con.keyCommands();
            byte[][] newKeys =
                    keys.stream().map(this::buildKey).toArray((len) -> new byte[keys.size()][]);
            Long result = redisKeyCommands.del(newKeys);
            if (result != null) {
                return CacheResp.SUCCESS_WITHOUT_MSG;
            } else {
                return new CacheResp(CacheRespCode.FAIL, "result:" + result);
            }
        } catch (Exception ex) {
            log.error("REMOVE_ALL key:{}, error:", "keys(" + keys.size() + ")", ex);
            return new CacheResp(ex);
        } finally {
            closeConnection(con);
        }
    }

    @Override
    public <T> T unwrap(Class<T> clazz) {
        if (RedisConnectionFactory.class.isAssignableFrom(clazz)) {
            return (T) connectionFactory;
        }
        throw new IllegalArgumentException(clazz.getName());
    }

    @Override
    public RedisSpringDataCacheConfig<K, V> config() {
        return this.config;
    }

    @Override
    public Object evalLuaScript(String script, K key, Object... args) {
        RedisConnection con = null;
        try {
            // 构建 Redis key（byte[] 类型）
            byte[] keyBytes = buildKey(key);

            // 构建参数列表，将所有参数转换为 byte[]
            List<byte[]> argvList = new ArrayList<>(args.length);
            for (Object arg : args) {
                if (arg instanceof String) {
                    argvList.add(((String) arg).getBytes());
                } else if (arg instanceof byte[]) {
                    argvList.add((byte[]) arg);
                } else {
                    argvList.add(String.valueOf(arg).getBytes());
                }
            }

            // 合并 KEYS 和 ARGV 为一个数组
            byte[][] keysAndValues = new byte[1 + argvList.size()][];
            // KEYS[1]
            keysAndValues[0] = keyBytes;
            for (int i = 0; i < argvList.size(); i++) {
                // ARGV[i+1]
                keysAndValues[1 + i] = argvList.get(i);
            }

            con = connectionFactory.getConnection();
            RedisScriptingCommands scriptingCommands = con.scriptingCommands();

            // numKeys = 1 (表示有 1 个 key)
            return scriptingCommands.eval(script.getBytes(), ReturnType.INTEGER, 1, keysAndValues);

        } catch (Exception e) {
            log.error(
                    "[evalLuaScript] Failed to execute Lua script. Key={}, error={}",
                    key,
                    e.getMessage(),
                    e);
            return null;
        } finally {
            closeConnection(con);
        }
    }
}
