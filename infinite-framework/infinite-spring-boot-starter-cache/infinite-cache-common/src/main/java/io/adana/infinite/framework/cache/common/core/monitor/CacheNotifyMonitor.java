package io.adana.infinite.framework.cache.common.core.monitor;

import io.adana.infinite.framework.cache.common.core.cache.AbstractCache;
import io.adana.infinite.framework.cache.common.core.event.CacheEvent;
import io.adana.infinite.framework.cache.common.core.function.CacheMonitor;
import io.adana.infinite.framework.cache.common.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.common.core.util.CacheUtil;

/**
 * @author stanley
 * @description: TODO
 * @datetime 2025-05-23 11:37
 * @version: 1.0
 */
public class CacheNotifyMonitor implements CacheMonitor {

    private final BroadcastManager broadcastManager;

    private final String groupName;

    private final String cacheName;

    private final String messageId;

    public CacheNotifyMonitor(BroadcastManager broadcastManager, String groupName, String cacheName, String messageId) {
        this.broadcastManager = broadcastManager;
        this.groupName = groupName;
        this.cacheName = cacheName;
        if (broadcastManager != null) {
            this.messageId = broadcastManager.getMessageId();
        } else {
            this.messageId = null;
        }
    }

    @Override
    public <K, V> void afterOperation(CacheEvent<K, V> event) {
        // todo 在这里实现通知逻辑
        if (this.broadcastManager == null) {
            return;
        }
        AbstractCache absCache = CacheUtil.getAbstractCache(event.getCache());
        if (absCache.isClosed()) {
            return;
        }
//        AbstractEmbeddedCache localCache = getLocalCache(absCache);
//        if (localCache == null) {
//            return;
//        }
//
//        CacheMessage m = new CacheMessage();
//        m.setArea(area);
//        m.setCacheName(cacheName);
//        m.setSourceId(sourceId);
//
//        switch (event.getEventType()) {
//            case PUT:
//                m.setType(CacheMessage.TYPE_PUT);
//                m.setKeys(new Object[]{convertKey(event.getKey(), localCache)});
//                break;
//            case EVICT:
//                m.setType(CacheMessage.TYPE_REMOVE);
//                m.setKeys(new Object[]{convertKey(event.getKey(), localCache)});
//                break;
//            case PUT_ALL:
//                m.setType(CacheMessage.TYPE_PUT_ALL);
//                if (event.getMap() != null) {
//                    m.setKeys(event.getMap().keySet().stream().map(k -> convertKey(k, localCache)).toArray());
//                }
//                break;
//            case EVICT_ALL:
//                m.setType(CacheMessage.TYPE_REMOVE_ALL);
//                if (event.getKeys() != null) {
//                    m.setKeys(event.getKeys().stream().map(k -> convertKey(k, localCache)).toArray());
//                }
//                break;
//            default:
//                // GET 和 GET_ALL 操作不需要广播
//                return;
//        }
//
//        broadcastManager.publish(m);
    }
}
