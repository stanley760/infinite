package io.adana.infinite.framework.cache.common.core.event;

import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.common.core.domain.response.MultiGetResp;
import lombok.Getter;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 9:55
 * @version: 1.0
 */
@Getter
public class CacheEvent<K, V> {

    private final long timestamp = System.currentTimeMillis();
    private final int sequence;
    private static final AtomicInteger SEQUENCE = new AtomicInteger(0);


    private final Cache<K, V> cache;

    private final EventType eventType;

    private final long millis;

    private K key;

    private V value;

    private Set<? extends K> keys;

    private Map<? extends K, ? extends V> map;

    private CacheResp resp;

    private CacheGetResp<V> getResp;

    private MultiGetResp<K, V> multiGetResp;

    public CacheEvent(Cache<K, V> cache, EventType eventType, long millis) {
        this.cache = cache;
        this.sequence = SEQUENCE.incrementAndGet();
        this.eventType = eventType;
        this.millis = millis;
    }

    /**
     * 创建GET事件
     */
    public static <K, V> CacheEvent<K, V> createGetEvent(
            Cache<K, V> cache, long millis, K key, CacheGetResp<V> resp) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.GET, millis);
        event.key = key;
        event.getResp = resp;
        return event;
    }

    /**
     * 创建GET_ALL事件
     */
    public static <K, V> CacheEvent<K, V> createGetAllEvent(
            Cache<K, V> cache, long millis, Set<? extends K> keys, MultiGetResp<K, V> result) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.GET_ALL, millis);
        event.keys = keys;
        event.multiGetResp = result;
        return event;
    }

    /**
     * 创建PUT事件
     */
    public static <K, V> CacheEvent<K, V> createPutEvent(
            Cache<K, V> cache, long millis, K key, V value, CacheResp result) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.PUT, millis);
        event.key = key;
        event.value = value;
        event.resp = result;
        return event;
    }

    public static <K, V> CacheEvent<K, V> createPutAllEvent(
            Cache<K, V> cache, long millis, Map<? extends K, ? extends V> map, CacheResp result) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.PUT_ALL, millis);
        event.map = map;
        event.resp = result;
        return event;
    }

    public static <K, V> CacheEvent<K, V> createEvictEvent(
            Cache<K, V> cache, long millis, K key, CacheResp result) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.EVICT, millis);
        event.key = key;
        event.resp = result;
        return event;
    }

    public static <K, V> CacheEvent<K, V> createEvictAllEvent(Cache<K, V> cache, long millis, Set<? extends K> keys, CacheResp resp) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.EVICT_ALL, millis);
        event.keys = keys;
        event.resp = resp;
        return event;
    }

    public static <K, V> CacheEvent<K, V> createLoadEvent(Cache<K, V> cache, long millis, K key, V value, CacheResp resp) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.LOAD, millis);
        event.key = key;
        event.value = value;
        event.resp = resp;
        return event;
    }

    public static <K, V> CacheEvent<K, V> createLoadAllEvent(Cache<K, V> cache, long millis, Set<? extends K> keys,
                                                             Map<? extends K, ? extends V> map, CacheResp resp) {
        CacheEvent<K, V> event = new CacheEvent<>(cache, EventType.LOAD_ALL, millis);
        event.keys = keys;
        event.map = map;
        event.resp = resp;
        return event;
    }

    // 比较方法
    public int compareTo(CacheEvent<K, V> other) {
        int timeCompare = Long.compare(this.timestamp, other.timestamp);
        return timeCompare != 0 ? timeCompare : Integer.compare(this.sequence, other.sequence);
    }
}
