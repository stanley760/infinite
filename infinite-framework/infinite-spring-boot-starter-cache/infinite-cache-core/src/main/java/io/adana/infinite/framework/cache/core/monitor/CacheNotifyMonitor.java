package io.adana.infinite.framework.cache.core.monitor;

import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.event.CacheEvent;
import io.adana.infinite.framework.cache.core.function.CacheMonitor;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.AbstractCache;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.embedded.AbstractEmbeddedCache;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.cache.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @date 2025-05-23 11:37
 * @version 1.0
 */
public class CacheNotifyMonitor<K, V> implements CacheMonitor<K, V> {

    private final BroadcastManager<K, V> broadcastManager;

    private final String groupName;

    private final String cacheName;

    private final String sourceId;

    public CacheNotifyMonitor(CacheManager<K, V> cacheManager, String groupName, String cacheName) {
        this.broadcastManager = cacheManager.getBroadcastManager(groupName);
        this.groupName = groupName;
        this.cacheName = cacheName;
        if (broadcastManager != null) {
            this.sourceId = broadcastManager.getSourceId();
        } else {
            this.sourceId = null;
        }
    }

    public CacheNotifyMonitor(CacheManager<K, V> cacheManager, String cacheName) {
        this(cacheManager, CacheConstant.DEFAULT_GROUP, cacheName);
    }

    @Override
    public void afterOperation(CacheEvent<K, V> event) {
        if (this.broadcastManager == null) {
            return;
        }
        AbstractCache<K, V> absCache = CacheUtil.getAbstractCache(event.getCache());
        if (absCache.isClosed()) {
            return;
        }
        AbstractEmbeddedCache<K, V> localCache = getLocalCache(absCache);
        if (localCache == null) {
            return;
        }

        CacheMessage m = new CacheMessage();
        m.setGroup(groupName);
        m.setCacheName(cacheName);
        m.setSourceId(sourceId);

        switch (event.getEventType()) {
            case PUT:
                m.setType(CacheMessage.TYPE_PUT);
                m.setKeys(new Object[] {convertKey(event.getKey(), localCache)});
                break;
            case EVICT:
                m.setType(CacheMessage.TYPE_REMOVE);
                m.setKeys(new Object[] {convertKey(event.getKey(), localCache)});
                break;
            case PUT_ALL:
                m.setType(CacheMessage.TYPE_PUT_ALL);
                if (event.getMap() != null) {
                    m.setKeys(
                            event.getMap().keySet().stream()
                                    .map(k -> convertKey(k, localCache))
                                    .toArray());
                }
                break;
            case EVICT_ALL:
                m.setType(CacheMessage.TYPE_REMOVE_ALL);
                if (event.getKeys() != null) {
                    m.setKeys(
                            event.getKeys().stream().map(k -> convertKey(k, localCache)).toArray());
                }
                break;
            default:
                // GET 和 GET_ALL 操作不需要广播
                return;
        }

        broadcastManager.publish(m);
    }

    private Object convertKey(K key, AbstractEmbeddedCache<K, V> localCache) {
        Function<K, Object> keyConvertor = localCache.config().getKeyConvertor();
        if (keyConvertor == null) {
            return key;
        } else {
            return keyConvertor.apply(key);
        }
    }

    private AbstractEmbeddedCache<K, V> getLocalCache(AbstractCache<K, V> absCache) {
        if (!(absCache instanceof MultiLevelCache)) {
            return null;
        }
        for (Cache cache : ((MultiLevelCache<K, V>) absCache).getCaches()) {
            if (cache instanceof AbstractEmbeddedCache) {
                return (AbstractEmbeddedCache<K, V>) cache;
            }
        }
        return null;
    }
}
