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
 * @version 1.0
 * @date 2025-05-22 17:48
 */
@Setter
@Getter
@Slf4j
public abstract class BroadcastManager<K, V> implements AutoCloseable {

    private final String sourceId = UUID.randomUUID().toString();

    private final CacheManager<K, V> cacheManager;

    /** 配置刷新消息监听器（P2）：管理端覆盖应用器注册 */
    private final java.util.List<java.util.function.Consumer<CacheMessage>> configRefreshListeners =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    public BroadcastManager(CacheManager<K, V> cacheManager) {
        this.cacheManager = cacheManager;
    }

    /** 注册配置刷新监听器（幂等由调用方保证） */
    public void addConfigRefreshListener(java.util.function.Consumer<CacheMessage> listener) {
        if (listener != null) {
            configRefreshListeners.add(listener);
        }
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
        if (cacheMessage.getType() == CacheMessage.TYPE_CONFIG_REFRESH
                || cacheMessage.getType() == CacheMessage.TYPE_POLICY_REFRESH) {
            for (java.util.function.Consumer<CacheMessage> listener : configRefreshListeners) {
                try {
                    listener.accept(cacheMessage);
                } catch (Throwable e) {
                    log.error("config refresh listener error", e);
                }
            }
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
