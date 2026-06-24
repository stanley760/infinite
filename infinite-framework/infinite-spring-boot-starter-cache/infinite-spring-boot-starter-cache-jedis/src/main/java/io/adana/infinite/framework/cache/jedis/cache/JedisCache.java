package io.adana.infinite.framework.cache.jedis.cache;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.domain.response.*;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.support.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.jedis.enums.CommandType;
import io.adana.infinite.framework.cache.jedis.executor.JedisCacheCommand;
import io.adana.infinite.framework.cache.jedis.executor.JedisCommandExecutor;
import java.io.Closeable;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
import redis.clients.jedis.*;
import redis.clients.jedis.commands.*;
import redis.clients.jedis.params.SetParams;
import redis.clients.jedis.providers.ClusterConnectionProvider;
import redis.clients.jedis.util.Pool;

/**
 * @author stanley
 * @description:
 * @date 2025-05-14 10:29
 * @version 1.0
 */
@Slf4j
@SuppressWarnings("unchecked")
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

    public static void closeJedis(Object maybeJedis) {
        if (maybeJedis instanceof Jedis) {
            close((Jedis) maybeJedis);
        }
    }

    private static void close(Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception e) {
            log.error("close jedis resource error: {}", e.toString());
        }
    }

    private void validateConfig(JedisCacheConfig<K, V> config) {
        if (config.getJedis() == null && config.getJedisPool() == null) {
            throw new CacheConfigException("no jedis");
        }
        if (config.getJedis() != null && config.getJedisPool() != null) {
            throw new CacheConfigException("'jedis' and 'jedisPool' can't set simultaneously");
        }
        if (config.getJedis() != null && config.getJedisSlavePools() != null) {
            throw new CacheConfigException(
                    "'jedisSlavePools' should work with 'jedisPool' in RedisCacheConfig");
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
                log.error(
                        "length of slaveReadWeights and jedisSlavePools not equals, using default weights");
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
    protected CacheGetResp<V> operateGet(K key) {
        try (AutoCloseable commands = (AutoCloseable) readCommands()) {
            byte[] newKey = buildKey(key);
            byte[] bytes = ((StringBinaryCommands) commands).get(newKey);
            if (bytes != null) {
                CacheValueHolder<V> holder = (CacheValueHolder<V>) valueDecoder.apply(bytes);
                if (System.currentTimeMillis() >= holder.getExpireTime()) {
                    return CacheGetResp.expired();
                }
                return new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);
            }
            return CacheGetResp.notExists();
        } catch (Exception ex) {
            log.error("The operation of get key: {} have an error:", key, ex);
            return new CacheGetResp<>(ex);
        }
    }

    @Override
    protected MultiGetResp<K, V> operateGetAll(Set<? extends K> keys) {
        if (keys == null || keys.isEmpty()) {
            return new MultiGetResp<>(CacheRespCode.SUCCESS, null, Collections.emptyMap());
        }

        Map<K, CacheGetResp<V>> result = new HashMap<>();

        try (AutoCloseable commands = (AutoCloseable) readCommands()) {
            ArrayList<K> keyList = new ArrayList<>(keys);
            byte[][] newKeys = keyList.stream().map(this::buildKey).toArray(byte[][]::new);
            StringBinaryCommands readCommands = (StringBinaryCommands) commands;
            return this
                    .<StringBinaryCommands, StringPipelineBinaryCommands, MultiGetResp<K, V>>
                            doWithPipeline(
                                    readCommands,
                                    false,
                                    (pipeline) -> {
                                        List<byte[]> results =
                                                Optional.ofNullable(pipeline)
                                                        .map(
                                                                p -> {
                                                                    List<Response<byte[]>>
                                                                            responseList =
                                                                                    Arrays.stream(
                                                                                                    newKeys)
                                                                                            .map(
                                                                                                    p
                                                                                                            ::get)
                                                                                            .toList();
                                                                    sync(p);
                                                                    return responseList.stream()
                                                                            .map(Response::get)
                                                                            .collect(
                                                                                    Collectors
                                                                                            .toList());
                                                                })
                                                        .orElseGet(
                                                                () -> readCommands.mget(newKeys));

                                        Map<K, CacheGetResp<V>> resultMap =
                                                IntStream.range(0, results.size())
                                                        .collect(
                                                                HashMap::new,
                                                                (map, i) -> {
                                                                    byte[] value = results.get(i);
                                                                    K key = keyList.get(i);
                                                                    map.put(
                                                                            key,
                                                                            value != null
                                                                                    ? parseCacheResult(
                                                                                            value)
                                                                                    : CacheGetResp
                                                                                            .notExists());
                                                                },
                                                                HashMap::putAll);
                                        result.putAll(resultMap);
                                        return new MultiGetResp<>(
                                                CacheRespCode.SUCCESS, null, resultMap);
                                    });

        } catch (Exception ex) {
            log.error("getAll keys({})", keys.size(), ex);
            return !result.isEmpty()
                    ? new MultiGetResp<>(CacheRespCode.PART_SUCCESS, ex.toString(), result)
                    : new MultiGetResp<>(ex);
        }
    }

    private CacheGetResp<V> parseCacheResult(byte[] value) {
        if (value == null) {
            return CacheGetResp.notExists();
        }

        CacheValueHolder<V> holder = (CacheValueHolder<V>) valueDecoder.apply(value);
        return System.currentTimeMillis() >= holder.getExpireTime()
                ? CacheGetResp.expired()
                : new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);
    }

    private <C, P, R> R doWithPipeline(C commands, boolean pipelineFirst, Function<P, R> function) {
        Closeable closeable = null;
        P pipeline = null;
        try {
            if (commands instanceof JedisCluster) {
                ClusterPipeline clusterPipeline = new ClusterPipeline(provider);
                closeable = clusterPipeline;
                pipeline = (P) clusterPipeline;
            }
            if (pipelineFirst && commands instanceof JedisPooled) {
                Connection connection = ((JedisPooled) commands).getPool().getResource();
                closeable = connection;
                pipeline = (P) new Pipeline(connection);
            }
            if (commands instanceof Jedis) {
                pipeline = (P) new Pipeline((Jedis) commands);
            }
            return function.apply(pipeline);
        } finally {
            closeJedis(commands);
            close(closeable);
        }
    }

    private <T> void sync(T pipeline) {
        if (pipeline instanceof Pipeline) {
            ((Pipeline) pipeline).sync();
        } else if (pipeline instanceof ClusterPipeline) {
            ((ClusterPipeline) pipeline).sync();
        } else {
            throw new UnsupportedOperationException("unrecognized pipeline type");
        }
    }

    @Override
    protected CacheResp operatePut(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        StringBinaryCommands commands = null;
        try (AutoCloseable writeCommands = (AutoCloseable) writeCommands()) {
            CacheValueHolder<V> holder =
                    new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
            byte[] newKey = buildKey(key);
            commands = (StringBinaryCommands) writeCommands;
            String rt =
                    commands.psetex(
                            newKey,
                            timeUnit.toMillis(expireAfterWrite),
                            valueEncoder.apply(holder));
            return "OK".equals(rt)
                    ? CacheResp.SUCCESS_WITHOUT_MSG
                    : new CacheResp(CacheRespCode.FAIL, rt);
        } catch (Exception ex) {
            log.error("put the key: {}, errors: ", key, ex);
            return new CacheResp(ex);
        } finally {
            closeJedis(commands);
        }
    }

    @Override
    protected CacheResp operatePutIfAbsent(
            K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        StringBinaryCommands commands = null;
        try (AutoCloseable writeCommands = (AutoCloseable) writeCommands()) {
            CacheValueHolder<V> holder =
                    new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
            byte[] newKey = buildKey(key);
            SetParams params = new SetParams();
            params.nx().px(timeUnit.toMillis(expireAfterWrite));
            commands = (StringBinaryCommands) writeCommands;
            String rt = commands.set(newKey, valueEncoder.apply(holder), params);
            if ("OK".equals(rt)) {
                return CacheResp.SUCCESS_WITHOUT_MSG;
            } else if (rt == null) {
                return CacheResp.EXISTS_WITHOUT_MSG;
            } else {
                return new CacheResp(CacheRespCode.FAIL, rt);
            }
        } catch (Exception ex) {
            log.error("PutIfAbsent which key is {}, exception: ", key, ex);
            return new CacheResp(ex);
        } finally {
            closeJedis(commands);
        }
    }

    @Override
    protected CacheResp operatePutAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        if (map == null || map.isEmpty()) {
            return CacheResp.SUCCESS_WITHOUT_MSG;
        }
        try (AutoCloseable writeCommands = (AutoCloseable) writeCommands()) {
            StringBinaryCommands commands = (StringBinaryCommands) writeCommands;
            return this
                    .<StringBinaryCommands, StringPipelineBinaryCommands, CacheResp>doWithPipeline(
                            commands,
                            true,
                            pipeline -> {
                                AtomicInteger failCount = new AtomicInteger(0);
                                List<Response<String>> responses =
                                        map.entrySet().stream()
                                                .map(
                                                        en -> {
                                                            CacheValueHolder<V> holder =
                                                                    new CacheValueHolder<>(
                                                                            en.getValue(),
                                                                            timeUnit.toMillis(
                                                                                    expireAfterWrite));
                                                            return pipeline.psetex(
                                                                    buildKey(en.getKey()),
                                                                    timeUnit.toMillis(
                                                                            expireAfterWrite),
                                                                    valueEncoder.apply(holder));
                                                        })
                                                .toList();

                                sync(pipeline);
                                responses.forEach(
                                        resp -> {
                                            if (!"OK".equals(resp.get())) {
                                                failCount.getAndIncrement();
                                            }
                                        });
                                return failCount.get() == 0
                                        ? CacheResp.SUCCESS_WITHOUT_MSG
                                        : failCount.get() == map.size()
                                                ? CacheResp.FAIL_WITHOUT_MSG
                                                : CacheResp.PART_SUCCESS_WITHOUT_MSG;
                            });
        } catch (Exception ex) {
            log.error(
                    "the operation of putAll, parameters: {}, error: ",
                    "map(" + map.size() + ")",
                    ex);
            return new CacheResp(ex);
        }
    }

    @Override
    protected CacheResp operateEvict(K key) {
        KeyBinaryCommands commands = null;
        try (AutoCloseable writeCommands = (AutoCloseable) writeCommands()) {
            commands = (KeyBinaryCommands) writeCommands;
            byte[] newKey = buildKey(key);
            long rt = commands.del(newKey);
            return switch ((int) rt) {
                case 1 -> CacheResp.SUCCESS_WITHOUT_MSG;
                case 0 -> new CacheResp(CacheRespCode.NOT_EXISTS, null);
                default -> CacheResp.FAIL_WITHOUT_MSG;
            };
        } catch (Exception ex) {
            log.error("evict the key: {}, exception: ", key, ex);
            return new CacheResp(ex);
        } finally {
            closeJedis(commands);
        }
    }

    @Override
    protected CacheResp operateEvictAll(Set<? extends K> keys) {
        if (keys == null || keys.isEmpty()) {
            return CacheResp.SUCCESS_WITHOUT_MSG;
        }
        long[] count = new long[1];
        try (AutoCloseable writeCommands = (AutoCloseable) writeCommands()) {
            KeyBinaryCommands commands = (KeyBinaryCommands) writeCommands;
            byte[][] newKeys =
                    keys.stream().map(this::buildKey).toArray((len) -> new byte[keys.size()][]);
            return this.<KeyBinaryCommands, KeyPipelineBinaryCommands, CacheResp>doWithPipeline(
                    commands,
                    false,
                    (pipeline) -> {
                        Optional.ofNullable(pipeline)
                                .ifPresentOrElse(
                                        p -> {
                                            Arrays.stream(newKeys)
                                                    .peek(p::del)
                                                    .forEach(k -> count[0]++);
                                            sync(pipeline);
                                        },
                                        () -> commands.del(newKeys));

                        return CacheResp.SUCCESS_WITHOUT_MSG;
                    });
        } catch (Exception ex) {
            log.error(
                    "EvictAll which parameters: {}, exception: ", "keys(" + keys.size() + ")", ex);
            if (count[0] > 0) {
                return new CacheResp(CacheRespCode.PART_SUCCESS, ex.toString());
            } else {
                return new CacheResp(ex);
            }
        }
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

    @Override
    public Object evalLuaScript(String script, K key, Object... args) {
        try (AutoCloseable writeCommands = (AutoCloseable) writeCommands()) {
            ScriptingKeyBinaryCommands commands = (ScriptingKeyBinaryCommands) writeCommands;
            return this
                    .<ScriptingKeyBinaryCommands, ScriptingKeyPipelineBinaryCommands, Object>
                            doWithPipeline(
                                    commands,
                                    true,
                                    pipeline -> {
                                        // 构建 Redis key（转换为 byte[]）
                                        byte[] keyBytes = buildKey(key);

                                        // 构建参数数组：[key, arg1, arg2, ...]
                                        byte[][] params = new byte[1 + args.length][];
                                        params[0] = keyBytes;
                                        for (int i = 0; i < args.length; i++) {
                                            Object arg = args[i];
                                            if (arg instanceof String) {
                                                params[1 + i] = ((String) arg).getBytes();
                                            } else if (arg instanceof byte[]) {
                                                params[1 + i] = (byte[]) arg;
                                            } else {
                                                params[1 + i] = String.valueOf(arg).getBytes();
                                            }
                                        }

                                        // 执行 Lua 脚本
                                        // eval(script, keyCount, key1, key2, ..., arg1, arg2, ...)
                                        // keyCount = 1 表示 params 中第一个元素是 key，其余都是参数
                                        Response<Object> response =
                                                pipeline.eval(script.getBytes(), 1, params);
                                        sync(pipeline);
                                        return response.get();
                                    });
        } catch (Exception e) {
            log.error(
                    "[evalLuaScript] Failed to execute Lua script. Key={}, error={}",
                    key,
                    e.getMessage(),
                    e);
            return null;
        }
    }
}
