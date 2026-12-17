package io.adana.infinite.framework.cache.core.monitor;

import io.adana.infinite.framework.cache.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.domain.response.MultiGetResp;
import io.adana.infinite.framework.cache.core.event.CacheEvent;
import io.adana.infinite.framework.cache.core.event.EventType;
import io.adana.infinite.framework.cache.core.function.CacheMonitor;
import io.adana.infinite.framework.cache.core.support.stat.CacheStat;
import io.adana.infinite.framework.cache.core.support.stat.OperationStat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * @author ywb
 * @date 2025-06-16 9:50
 * @version 1.0
 */
@Slf4j
public class DefaultCacheMonitor<K, V> implements CacheMonitor<K, V> {

    private final ReentrantLock reentrantLock = new ReentrantLock();

    protected CacheStat cacheStat;
    @Getter private final String cacheName;
    @Getter private final String group;
    private volatile CacheEvent<K, V> lastProcessedEvent;

    public DefaultCacheMonitor(String cacheName) {
        this(null, cacheName);
    }

    public DefaultCacheMonitor(String group, String cacheName) {
        if (cacheName == null) {
            throw new IllegalArgumentException("Cache name cannot be null");
        }
        this.group = group;
        this.cacheName = cacheName;
        resetStat();
    }

    public void resetStat() {
        reentrantLock.lock();
        try {
            cacheStat =
                    CacheStat.builder()
                            .group(group)
                            .cacheName(cacheName)
                            .startTime(System.currentTimeMillis())
                            .build();
            lastProcessedEvent = null;
        } finally {
            reentrantLock.unlock();
        }
    }

    public CacheStat getCacheStat() {
        reentrantLock.lock();
        try {
            CacheStat stat = cacheStat.clone();
            stat.setStatEndTime(System.currentTimeMillis());
            return stat;
        } finally {
            reentrantLock.unlock();
        }
    }

    @Override
    public void afterOperation(CacheEvent<K, V> event) {
        reentrantLock.lock();
        try {
            // 使用 compareTo 方法进行事件顺序检查
            if (lastProcessedEvent != null && event.compareTo(lastProcessedEvent) <= 0) {
                // 如果当前事件的时间戳和序列号都不大于最后处理的事件，则跳过
                return;
            }
            // 更新最后处理的事件
            lastProcessedEvent = event;

            EventType eventType = event.getEventType();
            switch (eventType) {
                case GET:
                    afterGet(event.getMillis(), event.getGetResp());
                    break;
                case PUT:
                    afterPut(event.getMillis(), event.getResp());
                    break;
                case EVICT:
                    afterRemove(event.getMillis(), event.getResp());
                    break;
                case LOAD:
                    afterLoad(event.getMillis(), event.getResp().isSuccess());
                    break;
                case GET_ALL:
                    afterGetAll(event.getMillis(), event.getKeys(), event.getMultiGetResp());
                    break;
                case LOAD_ALL:
                    afterLoadAll(event.getMillis(), event.getKeys(), event.getResp().isSuccess());
                    break;
                case PUT_ALL:
                    afterPutAll(event.getMillis(), event.getMap(), event.getResp());
                    break;
                case EVICT_ALL:
                    afterRemoveAll(event.getMillis(), event.getKeys(), event.getResp());
                    break;
                default:
                    log.warn("Unknown event type: {}", eventType);
            }
        } finally {
            reentrantLock.unlock();
        }
    }

    private void afterGet(long millis, CacheGetResp<V> getResp) {
        OperationStat stat = cacheStat.getGetStat();
        stat.updateTime(millis);
        parseSingleGet(getResp);
    }

    private void parseSingleGet(CacheGetResp<V> result) {

        switch (result.getResultCode()) {
            case SUCCESS:
                cacheStat.incrementGetHitCount();
                break;
            case NOT_EXISTS:
                cacheStat.incrementGetMissCount();
                break;
            case EXPIRED:
                cacheStat.incrementGetExpireCount();
                break;
            case FAIL:
                cacheStat.incrementGetFailCount();
                break;
            default:
                log.warn("cache get return unexpected code: {}", result.getResultCode());
        }
    }

    private void afterPut(long millis, CacheResp result) {
        OperationStat stat = cacheStat.getPutStat();
        stat.updateTime(millis);
        switch (result.getResultCode()) {
            case SUCCESS:
                cacheStat.incrementPutSuccessCount();
                break;
            case FAIL:
            case PART_SUCCESS:
                cacheStat.incrementPutFailCount();
                break;
            case EXISTS:
                break;
            default:
                log.warn("cache PUT return unexpected code: {}", result.getResultCode());
        }
    }

    private void afterRemove(long millis, CacheResp result) {
        OperationStat stat = cacheStat.getRemoveStat();
        stat.updateTime(millis);

        switch (result.getResultCode()) {
            case SUCCESS:
            case NOT_EXISTS:
                cacheStat.incrementRemoveSuccessCount();
                break;
            case FAIL:
            case PART_SUCCESS:
                cacheStat.incrementRemoveFailCount();
                break;
            default:
                log.warn("cache REMOVE return unexpected code: {}", result.getResultCode());
        }
    }

    private void afterLoad(long millis, boolean success) {
        OperationStat stat = cacheStat.getLoadStat();
        stat.updateTime(millis);
        if (success) {
            cacheStat.incrementLoadSuccessCount();
        } else {
            cacheStat.incrementLoadFailCount();
        }
    }

    private void afterLoadAll(long millis, Set<? extends K> keys, boolean success) {
        if (keys == null) {
            return;
        }
        int count = keys.size();
        OperationStat stat = cacheStat.getLoadStat();
        stat.updateTime(millis, count);
        if (success) {
            cacheStat.incrementLoadSuccessCount(count);
        } else {
            cacheStat.incrementLoadFailCount(count);
        }
    }

    private void afterGetAll(long millis, Set<? extends K> keys, MultiGetResp<K, V> result) {
        if (keys == null) {
            return;
        }
        int keyCount = keys.size();
        OperationStat stat = cacheStat.getGetStat();
        stat.updateTime(millis, keyCount);

        if (result.isSuccess() && result.getValues() != null) {
            Map<K, CacheGetResp<V>> resultValues = result.getValues();
            for (CacheGetResp<V> singleResult : resultValues.values()) {
                parseSingleGet(singleResult);
            }
        } else {
            cacheStat.incrementGetFailCount(keyCount);
        }
    }

    private void afterRemoveAll(long millis, Set<? extends K> keys, CacheResp result) {
        if (keys == null) {
            return;
        }
        int keyCount = keys.size();
        OperationStat stat = cacheStat.getRemoveStat();
        stat.updateTime(millis, keyCount);
        if (result.isSuccess()) {
            cacheStat.incrementRemoveSuccessCount(keyCount);
        } else {
            cacheStat.incrementRemoveFailCount(keyCount);
        }
    }

    private void afterPutAll(long millis, Map<? extends K, ? extends V> map, CacheResp result) {
        if (map == null) {
            return;
        }
        int keyCount = map.size();
        OperationStat stat = cacheStat.getPutStat();
        stat.updateTime(millis, keyCount);

        if (result.isSuccess()) {
            cacheStat.incrementPutSuccessCount(keyCount);
        } else {
            cacheStat.incrementPutFailCount(keyCount);
        }
    }
}
