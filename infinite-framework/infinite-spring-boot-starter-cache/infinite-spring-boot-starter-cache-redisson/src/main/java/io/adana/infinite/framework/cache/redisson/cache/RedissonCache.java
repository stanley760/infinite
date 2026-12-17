package io.adana.infinite.framework.cache.redisson.cache;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.domain.response.*;
import io.adana.infinite.framework.cache.core.exception.CacheEncodeException;
import io.adana.infinite.framework.cache.core.support.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.redisson.config.RedissonCacheConfig;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBatch;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.ByteArrayCodec;
import org.redisson.client.codec.Codec;
import org.springframework.util.CollectionUtils;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/04 11:14
 */
@Slf4j
public class RedissonCache<K, V> extends AbstractExternalCache<K, V> {

    private final RedissonClient redisson;
    private final RedissonCacheConfig<K, V> config;
    private final Function<Object, byte[]> valueEncoder;
    private final Function<byte[], Object> valueDecoder;

    public RedissonCache(final RedissonCacheConfig<K, V> config) {
        super(config);
        this.config = config;
        this.redisson = config.getRedissonClient();
        this.valueEncoder = config.getValueEncoder();
        this.valueDecoder = config.getValueDecoder();
    }

    protected String getCacheKey(final K key) {
        final byte[] keyBytes = buildKey(key);
        return new String(keyBytes, StandardCharsets.UTF_8);
    }

    private byte[] encoder(final CacheValueHolder<V> holder) {
        if (Objects.nonNull(holder)) {
            return valueEncoder.apply(holder);
        }
        return null;
    }

    private CacheValueHolder<V> decoder(final K key, final byte[] data) {
        return decoder(key, data, 0);
    }

    @SuppressWarnings({"unchecked"})
    private CacheValueHolder<V> decoder(final K key, final byte[] data, final int counter) {
        CacheValueHolder<V> holder = null;
        if (Objects.nonNull(data) && data.length > 0) {
            try {
                holder = (CacheValueHolder<V>) valueDecoder.apply(data);
            } catch (CacheEncodeException e) {
                holder = compatibleOldVal(key, data, counter + 1);
                if (Objects.isNull(holder)) {
                    log.error("key：{} decoder error: ", key, e);
                }
            } catch (Throwable e) {
                log.error("key: {} decoder error: ", key, e);
            }
        }
        return holder;
    }

    private CacheValueHolder<V> compatibleOldVal(
            final K key, final byte[] data, final int counter) {
        if (Objects.nonNull(key) && Objects.nonNull(data) && data.length > 0 && counter <= 1) {
            try {
                final Codec codec = this.redisson.getConfig().getCodec();
                if (Objects.nonNull(codec)) {
                    final Class<?> cls = ByteArrayCodec.class;
                    if (codec.getClass() != cls) {
                        final ByteBuf in = ByteBufAllocator.DEFAULT.buffer().writeBytes(data);
                        final byte[] out = (byte[]) codec.getValueDecoder().decode(in, null);
                        return decoder(key, out, counter);
                    }
                }
            } catch (Throwable e) {
                log.error("key: {} execute the method that compatibleOldVal errors: ", key, e);
            }
        }
        return null;
    }

    @Override
    protected CacheGetResp<V> operateGet(K key) {
        try {
            final RBucket<byte[]> bucket =
                    redisson.getBucket(getCacheKey(key), ByteArrayCodec.INSTANCE);
            final CacheValueHolder<V> holder = decoder(key, bucket.get());
            if (Objects.isNull(holder)) {
                return CacheGetResp.notExists();
            }
            final long now = System.currentTimeMillis();
            final long expire = holder.getExpireTime();
            if (expire > 0 && now > expire) {
                return CacheGetResp.expired();
            }
            return new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);

        } catch (Exception e) {
            log.error("key: {} execute the method that operateGet errors: ", key, e);
            return new CacheGetResp<>(e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    protected MultiGetResp<K, V> operateGetAll(Set<? extends K> keys) {
        try {
            final Map<K, CacheGetResp<V>> map = new HashMap<>(1 << 4);
            if (CollectionUtils.isEmpty(keys)) {
                return new MultiGetResp<>(CacheRespCode.SUCCESS, null, map);
            }
            final Map<K, String> keyMap = new HashMap<>(keys.size());
            keyMap.putAll(
                    keys.stream()
                            .collect(
                                    Collectors.toMap(
                                            Function.identity(),
                                            this::getCacheKey,
                                            (existing, replacement) -> existing)));
            if (keyMap.isEmpty()) {
                return new MultiGetResp<>(CacheRespCode.SUCCESS, null, map);
            }
            final Map<String, byte[]> kvMap =
                    this.redisson
                            .getBuckets(ByteArrayCodec.INSTANCE)
                            .get(keyMap.values().toArray(String[]::new));
            final long now = System.currentTimeMillis();

            keys.stream()
                    .parallel()
                    .forEach(
                            k -> {
                                String key = keyMap.get(k);
                                CacheGetResp<V> result =
                                        (CacheGetResp<V>)
                                                Optional.ofNullable(key)
                                                        .map(kvMap::get)
                                                        .map(bytes -> decoder(k, bytes))
                                                        .map(
                                                                holder -> {
                                                                    long expire =
                                                                            holder.getExpireTime();
                                                                    return (expire > 0
                                                                                    && now
                                                                                            >= expire)
                                                                            ? CacheGetResp.expired()
                                                                            : new CacheGetResp<>(
                                                                                    CacheRespCode
                                                                                            .SUCCESS,
                                                                                    null,
                                                                                    holder);
                                                                })
                                                        .orElse(CacheGetResp.notExists());
                                map.put(k, result);
                            });
            return new MultiGetResp<>(CacheRespCode.SUCCESS, null, map);
        } catch (Exception e) {
            log.error("keys: {} execute the method that operateGetAll errors: ", keys, e);
            return new MultiGetResp<>(e);
        }
    }

    @Override
    protected CacheResp operatePut(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        try {
            final CacheValueHolder<V> holder =
                    new CacheValueHolder<>(value, timeUnit.toMillis(expireAfterWrite));
            Duration duration = Duration.of(expireAfterWrite, timeUnit.toChronoUnit());

            this.redisson
                    .getBucket(getCacheKey(key), ByteArrayCodec.INSTANCE)
                    .set(encoder(holder), duration);
            return CacheGetResp.SUCCESS_WITHOUT_MSG;
        } catch (Throwable e) {
            log.error("put the key: {}, errors detail:", key, e);

            return new CacheResp(e);
        }
    }

    @Override
    protected CacheResp operatePutAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        try {
            if (Objects.nonNull(map) && !map.isEmpty()) {
                final long expire = timeUnit.toMillis(expireAfterWrite);
                final RBatch batch = this.redisson.createBatch();
                map.forEach(
                        (k, v) -> {
                            final CacheValueHolder<V> holder = new CacheValueHolder<>(v, expire);
                            batch.getBucket(getCacheKey(k), ByteArrayCodec.INSTANCE)
                                    .setAsync(encoder(holder), expireAfterWrite, timeUnit);
                        });
                batch.execute();
            }
            return CacheResp.SUCCESS_WITHOUT_MSG;
        } catch (Throwable e) {
            log.error("the method which named operatePutAll , map({}) error:", map.size(), e);
            return new CacheResp(e);
        }
    }

    @Override
    protected CacheResp operatePutIfAbsent(
            K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        try {
            final Duration expire = Duration.ofMillis(timeUnit.toMillis(expireAfterWrite));
            final CacheValueHolder<V> holder = new CacheValueHolder<>(value, expire.toMillis());
            final boolean success =
                    this.redisson
                            .getBucket(getCacheKey(key), ByteArrayCodec.INSTANCE)
                            .setIfAbsent(encoder(holder), expire);
            return success ? CacheResp.SUCCESS_WITHOUT_MSG : CacheResp.EXISTS_WITHOUT_MSG;
        } catch (Throwable e) {
            log.error("operatePutIfAbsent which key: {}, error: ", key, e);
            return new CacheResp(e);
        }
    }

    @Override
    protected CacheResp operateEvict(K key) {
        try {
            final boolean ret =
                    this.redisson.getBucket(getCacheKey(key), ByteArrayCodec.INSTANCE).delete();
            return ret ? CacheResp.SUCCESS_WITHOUT_MSG : CacheResp.FAIL_WITHOUT_MSG;
        } catch (Throwable e) {
            log.error("operateEvict key: {}, error: ", key, e);
            return new CacheResp(e);
        }
    }

    @Override
    protected CacheResp operateEvictAll(Set<? extends K> keys) {
        try {
            if (Objects.nonNull(keys) && !keys.isEmpty()) {
                final RBatch batch = this.redisson.createBatch();
                keys.forEach(
                        key ->
                                batch.getBucket(getCacheKey(key), ByteArrayCodec.INSTANCE)
                                        .deleteAsync());
                batch.execute();
            }
            return CacheResp.SUCCESS_WITHOUT_MSG;
        } catch (Throwable e) {
            log.error("operateEvictAll , keys({})", keys.size(), e);
            return new CacheResp(e);
        }
    }

    @Override
    public <T> T unwrap(Class<T> clazz) {
        if (RedissonClient.class.isAssignableFrom(clazz)) {
            return (T) redisson;
        }
        throw new IllegalArgumentException(clazz.getName());
    }

    @Override
    public Object evalLuaScript(String script, K key, Object... args) {
        try {
            // 构建 Redis key
            String cacheKey = getCacheKey(key);

            // 转换 args 为字符串
            List<Object> params = new ArrayList<>(args.length + 1);
            params.add(cacheKey);
            for (Object arg : args) {
                params.add(arg instanceof String ? arg : String.valueOf(arg));
            }

            // 执行 Lua 脚本
            // Redisson 使用 RScript 执行 Lua 脚本
            return redisson.getScript()
                    .eval(
                            org.redisson.api.RScript.Mode.READ_WRITE,
                            script,
                            org.redisson.api.RScript.ReturnType.LONG,
                            // 只有一个 key
                            java.util.Collections.singletonList(cacheKey),
                            // 其余作为参数
                            params.subList(1, params.size()).toArray());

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
        return this.config;
    }
}
