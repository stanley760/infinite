package io.adana.infinite.framework.cache.core.manager;

import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.embedded.AbstractEmbeddedCache;
import io.adana.infinite.framework.cache.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.cache.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description:
 * @date 2025-05-22 17:48
 * @version 1.0
 */
@Setter
@Getter
@Slf4j
public abstract class BroadcastManager<K, V> implements AutoCloseable {

    private final String sourceId = UUID.randomUUID().toString();

    private final CacheManager<K, V> cacheManager;

    public BroadcastManager(CacheManager<K, V> cacheManager) {
        this.cacheManager = cacheManager;
    }

    protected void checkConfig(ExternalCacheConfig<K, V> config) {
        if (config.getBroadcastChannel() == null) {
            throw new CacheConfigException("BroadcastChannel not set");
        }
        if (config.getValueEncoder() == null) {
            throw new CacheConfigException("no value encoder");
        }
        if (config.getValueDecoder() == null) {
            throw new CacheConfigException("no value decoder");
        }
    }

    // TODO "jedis"、lettuce、redisson
    public abstract CacheResp publish(CacheMessage cacheMessage);

    public abstract void startSubscribe();

    protected void processNotification(byte[] message, Function<byte[], Object> decoder) {
        try {
            if (message == null) {
                log.error("notify message is null");
                return;
            }
            Object value = decoder.apply(message);
            if (value == null) {
                log.error("notify message is null");
                return;
            }
            if (value instanceof CacheMessage) {
                processCacheMessage((CacheMessage) value);
            } else {
                log.error(
                        "the message is not instance of CacheMessage, class={}", value.getClass());
            }
        } catch (Throwable e) {
            log.error("receive cache notify error", e);
        }
    }

    private void processCacheMessage(CacheMessage cacheMessage) {
        if (sourceId.equals(cacheMessage.getSourceId())) {
            return;
        }
        Cache<K, V> cache =
                cacheManager.getCache(cacheMessage.getGroup(), cacheMessage.getCacheName());
        if (cache == null) {
            log.warn(
                    "Cache instance not exists: {},{}",
                    cacheMessage.getGroup(),
                    cacheMessage.getCacheName());
            return;
        }
        Cache<K, V> absCache = CacheUtil.getAbstractCache(cache);
        if (!(absCache instanceof MultiLevelCache)) {
            log.warn(
                    "Cache instance is not MultiLevelCache: {},{}",
                    cacheMessage.getGroup(),
                    cacheMessage.getCacheName());
            return;
        }
        Cache<K, V>[] caches = ((MultiLevelCache<K, V>) absCache).getCaches();
        Set<Object> keys = Stream.of(cacheMessage.getKeys()).collect(Collectors.toSet());
        for (Cache<K, V> c : caches) {
            Cache<K, V> localCache = CacheUtil.getAbstractCache(c);
            if (localCache instanceof AbstractEmbeddedCache) {
                ((AbstractEmbeddedCache<K, V>) localCache).removeAllValues(keys);
            } else {
                break;
            }
        }
    }

    @Override
    public void close() throws Exception {
        // do nothing
    }
}
