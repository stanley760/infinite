package io.adana.infinite.framework.cache.lettuce.cache;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.domain.response.*;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.executor.CacheExecutor;
import io.adana.infinite.framework.cache.core.support.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.lettuce.manager.LettuceRedisConnectionManager;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.KeyValue;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.ScriptOutputType;
import io.lettuce.core.SetArgs;
import io.lettuce.core.api.async.RedisKeyAsyncCommands;
import io.lettuce.core.api.async.RedisScriptingAsyncCommands;
import io.lettuce.core.api.async.RedisStringAsyncCommands;
import io.lettuce.core.api.sync.RedisStringCommands;
import io.lettuce.core.cluster.api.async.RedisClusterAsyncCommands;
import io.lettuce.core.cluster.api.reactive.RedisClusterReactiveCommands;
import io.lettuce.core.cluster.api.sync.RedisClusterCommands;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description:
 * @date 2025-05-14 10:29
 * @version 1.0
 */
@Slf4j
@SuppressWarnings({"unchecked", "rawtypes"})
public class LettuceRedisCache<K, V> extends AbstractExternalCache<K, V> {

    private final LettuceRedisCacheConfig<K, V> config;

    private final Function<Object, byte[]> valueEncoder;

    private final Function<byte[], Object> valueDecoder;

    private final AbstractRedisClient redisClient;

    private final LettuceRedisConnectionManager<K, V> connectionManager;

    private final RedisStringCommands<byte[], byte[]> stringCommands;

    private final RedisStringAsyncCommands<byte[], byte[]> stringAsyncCommands;

    private final RedisScriptingAsyncCommands<byte[], byte[]> scriptingAsyncCommands;

    private final RedisKeyAsyncCommands<byte[], byte[]> keyAsyncCommands;

    public LettuceRedisCache(LettuceRedisCacheConfig<K, V> config) {
        super(config);
        this.config = config;
        this.valueEncoder = config.getValueEncoder();
        this.valueDecoder = config.getValueDecoder();
        if (config.getRedisClient() == null) {
            throw new CacheConfigException("RedisClient is required");
        }
        if (config.isExpireAfterAccess()) {
            throw new CacheConfigException("expireAfterAccess is not supported");
        }
        redisClient = config.getRedisClient();
        connectionManager = (LettuceRedisConnectionManager) config.getConnection();
        connectionManager.init(redisClient, config.getConnection());
        stringCommands =
                (RedisStringCommands<byte[], byte[]>) connectionManager.commands(redisClient);
        stringAsyncCommands =
                (RedisStringAsyncCommands<byte[], byte[]>)
                        connectionManager.asyncCommands(redisClient);
        scriptingAsyncCommands =
                (RedisScriptingAsyncCommands<byte[], byte[]>)
                        connectionManager.asyncCommands(redisClient);
        keyAsyncCommands = (RedisKeyAsyncCommands<byte[], byte[]>) stringAsyncCommands;
    }

    @Override
    public <T> T unwrap(Class<T> clazz) {
        Objects.requireNonNull(clazz);
        if (AbstractRedisClient.class.isAssignableFrom(clazz)) {
            return (T) redisClient;
        } else if (RedisClusterCommands.class.isAssignableFrom(clazz)) {
            // RedisCommands extends RedisClusterCommands
            return (T) stringCommands;
        } else if (RedisClusterAsyncCommands.class.isAssignableFrom(clazz)) {
            // RedisAsyncCommands extends RedisClusterAsyncCommands
            return (T) stringAsyncCommands;
        } else if (RedisClusterReactiveCommands.class.isAssignableFrom(clazz)) {
            // RedisReactiveCommands extends RedisClusterReactiveCommands
            return (T) connectionManager.reactiveCommands(redisClient);
        }
        throw new IllegalArgumentException(clazz.getName());
    }

    @Override
    public Object evalLuaScript(String script, K key, Object... args) {
        try {
            // 构建 Redis key（byte[] 类型）
            byte[] keyBytes = buildKey(key);

            // 构建参数列表，将所有参数转换为 byte[]
            List<byte[]> params = new ArrayList<>(args.length);
            for (Object arg : args) {
                if (arg instanceof String) {
                    params.add(((String) arg).getBytes());
                } else if (arg instanceof byte[]) {
                    params.add((byte[]) arg);
                } else {
                    params.add(String.valueOf(arg).getBytes());
                }
            }

            // 执行 Lua 脚本
            // eval 方法签名: RedisFuture<T> eval(String script, ScriptOutputType type, K[] keys, V...
            // values)
            // 对于 byte[] 类型: eval(script, type, byte[][] keys, byte[]... values)
            byte[][] keys = new byte[][] {keyBytes};
            byte[][] values = params.toArray(new byte[0][]);
            RedisFuture<Object> future =
                    scriptingAsyncCommands.eval(script, ScriptOutputType.INTEGER, keys, values);

            // 同步等待结果
            return future.get();

        } catch (Exception e) {
            log.error(
                    "[evalLuaScript] Failed to execute Lua script. Key={}, error={}",
                    key,
                    e.getMessage(),
                    e);
            return null;
        }
    }

    @Override
    public CacheConfig<K, V> config() {
        return config;
    }

    private void setTimeout(CacheResp cr) {
        Duration d = Duration.ofMillis(config.getAsyncResultTimeoutInMillis());
        cr.setTimeout(d);
    }

    @Override
    protected CacheGetResp<V> operateGet(K key) {
        try {
            byte[] newKey = buildKey(key);
            RedisFuture<byte[]> future = stringAsyncCommands.get(newKey);
            CacheGetResp<V> result =
                    new CacheGetResp<>(
                            future.handleAsync(
                                    (valueBytes, ex) -> {
                                        if (ex != null) {
                                            log.error("GET key: {} , error:", key, ex);
                                            return new DataResp(ex);
                                        } else {
                                            try {
                                                if (valueBytes != null) {
                                                    CacheValueHolder<V> holder =
                                                            (CacheValueHolder<V>)
                                                                    valueDecoder.apply(valueBytes);
                                                    if (System.currentTimeMillis()
                                                            >= holder.getExpireTime()) {
                                                        return new DataResp(
                                                                CacheRespCode.EXPIRED, null, null);
                                                    } else {
                                                        return new DataResp(
                                                                CacheRespCode.SUCCESS,
                                                                null,
                                                                holder);
                                                    }
                                                } else {
                                                    return new DataResp(
                                                            CacheRespCode.NOT_EXISTS, null, null);
                                                }
                                            } catch (Exception exception) {
                                                log.error("GET key: {} , error:", key, exception);
                                                return new DataResp(exception);
                                            }
                                        }
                                    },
                                    CacheExecutor.defaultExecutor()));
            setTimeout(result);
            return result;
        } catch (Exception ex) {
            log.error("GET key: {} , error:", key, ex);
            return new CacheGetResp(ex);
        }
    }

    @Override
    protected MultiGetResp<K, V> operateGetAll(Set<? extends K> keys) {
        try {
            ArrayList<K> keyList = new ArrayList<>(keys);
            byte[][] newKeys = keyList.stream().map(this::buildKey).toArray(byte[][]::new);

            Map<K, CacheGetResp<V>> resultMap = new HashMap<>();
            if (newKeys.length == 0) {
                return new MultiGetResp<>(CacheRespCode.SUCCESS, null, resultMap);
            }
            RedisFuture<List<KeyValue<byte[], byte[]>>> mgetResults =
                    stringAsyncCommands.mget(newKeys);
            MultiGetResp<K, V> result =
                    new MultiGetResp<>(
                            mgetResults.handleAsync(
                                    (list, ex) -> {
                                        if (ex != null) {
                                            log.error(
                                                    "GET_ALL key:{}, error:",
                                                    "keys(" + keys.size() + ")",
                                                    ex);
                                            return new DataResp(ex);
                                        } else {
                                            try {
                                                for (int i = 0; i < list.size(); i++) {
                                                    KeyValue kv = list.get(i);
                                                    K key = keyList.get(i);
                                                    if (kv != null && kv.hasValue()) {
                                                        CacheValueHolder<V> holder =
                                                                (CacheValueHolder<V>)
                                                                        valueDecoder.apply(
                                                                                (byte[])
                                                                                        kv
                                                                                                .getValue());
                                                        if (System.currentTimeMillis()
                                                                >= holder.getExpireTime()) {
                                                            resultMap.put(
                                                                    key, CacheGetResp.expired());
                                                        } else {
                                                            CacheGetResp<V> r =
                                                                    new CacheGetResp<>(
                                                                            CacheRespCode.SUCCESS,
                                                                            null,
                                                                            holder);
                                                            resultMap.put(key, r);
                                                        }
                                                    } else {
                                                        resultMap.put(
                                                                key, CacheGetResp.notExists());
                                                    }
                                                }
                                                return new DataResp(
                                                        CacheRespCode.SUCCESS, null, resultMap);
                                            } catch (Exception exception) {
                                                log.error(
                                                        "GET_ALL key:{}, error:",
                                                        "keys(" + keys.size() + ")",
                                                        exception);
                                                return new DataResp(exception);
                                            }
                                        }
                                    },
                                    CacheExecutor.defaultExecutor()));
            setTimeout(result);
            return result;
        } catch (Exception ex) {
            log.error("GET_ALL key:{}, error:", "keys(" + keys.size() + ")", ex);
            return new MultiGetResp<>(ex);
        }
    }

    @Override
    protected CacheResp operatePut(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        try {
            CacheValueHolder<V> holder =
                    new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
            byte[] newKey = buildKey(key);
            RedisFuture<String> future =
                    stringAsyncCommands.psetex(
                            newKey,
                            timeUnit.toMillis(expireAfterWrite),
                            valueEncoder.apply(holder));
            CacheResp result =
                    new CacheResp(
                            future.handle(
                                    (rt, ex) -> {
                                        if (ex != null) {
                                            CacheExecutor.defaultExecutor()
                                                    .execute(
                                                            () ->
                                                                    log.error(
                                                                            "PUT the key:{}, error:",
                                                                            key,
                                                                            ex));
                                            return new DataResp(ex);
                                        } else {
                                            if ("OK".equals(rt)) {
                                                return new DataResp(
                                                        CacheRespCode.SUCCESS, null, null);
                                            } else {
                                                return new DataResp(CacheRespCode.FAIL, rt, null);
                                            }
                                        }
                                    }));
            setTimeout(result);
            return result;
        } catch (Exception ex) {
            log.error("PUT the key:{}, error:", key, ex);
            return new CacheResp(ex);
        }
    }

    @Override
    protected CacheResp operatePutIfAbsent(
            K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        try {
            CacheValueHolder<V> holder =
                    new CacheValueHolder(value, timeUnit.toMillis(expireAfterWrite));
            byte[] newKey = buildKey(key);
            RedisFuture<String> future =
                    stringAsyncCommands.set(
                            newKey,
                            valueEncoder.apply(holder),
                            SetArgs.Builder.nx().px(timeUnit.toMillis(expireAfterWrite)));

            CacheResp result =
                    new CacheResp(
                            future.handle(
                                    (rt, ex) -> {
                                        if (ex != null) {
                                            CacheExecutor.defaultExecutor()
                                                    .execute(
                                                            () ->
                                                                    log.error(
                                                                            "PUT_IF_ABSENT key : {} , error: ",
                                                                            key,
                                                                            ex));
                                            return new DataResp(ex);
                                        } else {
                                            if ("OK".equals(rt)) {
                                                return new DataResp(
                                                        CacheRespCode.SUCCESS, null, null);
                                            } else if (rt == null) {
                                                return new DataResp(
                                                        CacheRespCode.EXISTS, null, null);
                                            } else {
                                                return new DataResp(CacheRespCode.FAIL, rt, null);
                                            }
                                        }
                                    }));
            setTimeout(result);
            return result;
        } catch (Exception ex) {
            log.error("PUT_IF_ABSENT key : {} , error: ", key, ex);
            return new CacheResp(ex);
        }
    }

    @Override
    protected CacheResp operatePutAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        try {
            CompletionStage<Integer> future = CompletableFuture.completedFuture(0);
            for (Map.Entry<? extends K, ? extends V> en : map.entrySet()) {
                CacheValueHolder<V> holder =
                        new CacheValueHolder(en.getValue(), timeUnit.toMillis(expireAfterWrite));
                RedisFuture<String> resp =
                        stringAsyncCommands.psetex(
                                buildKey(en.getKey()),
                                timeUnit.toMillis(expireAfterWrite),
                                valueEncoder.apply(holder));
                future =
                        future.thenCombine(
                                resp,
                                (failCount, respStr) ->
                                        "OK".equals(respStr) ? failCount : failCount + 1);
            }
            CacheResp result =
                    new CacheResp(
                            future.handle(
                                    (failCount, ex) -> {
                                        if (ex != null) {
                                            CacheExecutor.defaultExecutor()
                                                    .execute(
                                                            () ->
                                                                    log.error(
                                                                            "PUT_ALL key:{}, error:",
                                                                            "map("
                                                                                    + map.size()
                                                                                    + ")",
                                                                            ex));
                                            return new DataResp(ex);
                                        } else {
                                            if (failCount == 0) {
                                                return new DataResp(
                                                        CacheRespCode.SUCCESS, null, null);
                                            } else if (failCount == map.size()) {
                                                return new DataResp(CacheRespCode.FAIL, null, null);
                                            } else {
                                                return new DataResp(
                                                        CacheRespCode.PART_SUCCESS, null, null);
                                            }
                                        }
                                    }));
            setTimeout(result);
            return result;
        } catch (Exception ex) {
            log.error("PUT_ALL key:{}, error:", "map(" + map.size() + ")", ex);
            return new CacheResp(ex);
        }
    }

    @Override
    protected CacheResp operateEvict(K key) {
        try {
            RedisFuture<Long> future = keyAsyncCommands.del(buildKey(key));
            CacheResp result =
                    new CacheResp(
                            future.handle(
                                    (rt, ex) -> {
                                        if (ex != null) {
                                            CacheExecutor.defaultExecutor()
                                                    .execute(
                                                            () ->
                                                                    log.error(
                                                                            "REMOVE the key:{}, error:",
                                                                            key,
                                                                            ex));
                                            return new DataResp(ex);
                                        } else {
                                            if (rt == null) {
                                                return new DataResp(CacheRespCode.FAIL, null, null);
                                            } else if (rt == 1) {
                                                return new DataResp(
                                                        CacheRespCode.SUCCESS, null, null);
                                            } else if (rt == 0) {
                                                return new DataResp(
                                                        CacheRespCode.NOT_EXISTS, null, null);
                                            } else {
                                                return new DataResp(CacheRespCode.FAIL, null, null);
                                            }
                                        }
                                    }));
            setTimeout(result);
            return result;
        } catch (Exception ex) {
            log.error("REMOVE the key:{}, error:", key, ex);
            return new CacheResp(ex);
        }
    }

    @Override
    protected CacheResp operateEvictAll(Set<? extends K> keys) {
        try {
            byte[][] newKeys =
                    keys.stream().map(this::buildKey).toArray((len) -> new byte[keys.size()][]);
            RedisFuture<Long> future = keyAsyncCommands.del(newKeys);
            CacheResp result =
                    new CacheResp(
                            future.handle(
                                    (v, ex) -> {
                                        if (ex != null) {
                                            CacheExecutor.defaultExecutor()
                                                    .execute(
                                                            () ->
                                                                    log.error(
                                                                            "REMOVE_ALL key:{}, error:",
                                                                            "keys("
                                                                                    + keys.size()
                                                                                    + ")",
                                                                            ex));
                                            return new DataResp(ex);
                                        } else {
                                            return new DataResp(CacheRespCode.SUCCESS, null, null);
                                        }
                                    }));
            setTimeout(result);
            return result;
        } catch (Exception ex) {
            log.error("REMOVE_ALL key:{}, error:", "keys(" + keys.size() + ")", ex);
            return new CacheResp(ex);
        }
    }
}
