package io.adana.infinite.framework.cache.core.event;

import io.adana.infinite.framework.cache.core.cache.Cache;
import lombok.Getter;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 9:55
 * @version: 1.0
 */
public class CacheEvent<K, V> {

    private final long timestamp = System.currentTimeMillis();
    private final int sequence;
    private static final AtomicInteger SEQUENCE = new AtomicInteger(0);

    @Getter
    private Cache<K, V> cache;

    public CacheEvent(Cache<K, V> cache) {
        this.cache = cache;
        this.sequence = SEQUENCE.incrementAndGet();
    }

    // 比较方法
    public int compareTo(CacheEvent<K, V> other) {
        int timeCompare = Long.compare(this.timestamp, other.timestamp);
        return timeCompare != 0 ? timeCompare : Integer.compare(this.sequence, other.sequence);
    }
}
