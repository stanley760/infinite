package io.adana.infinite.framework.cache.common.core.util;

import io.adana.infinite.framework.cache.common.core.cache.AbstractCache;
import io.adana.infinite.framework.cache.common.core.cache.Cache;
import io.adana.infinite.framework.cache.common.core.cache.ProxyCache;
import io.adana.infinite.framework.cache.common.core.event.CacheEvent;
import io.adana.infinite.framework.cache.common.core.function.CacheLoader;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheResp;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 17:00
 * @version: 1.0
 */
public class CacheUtil {

    public static <K, V> AbstractCache<K, V> getAbstractCache(Cache<K, V> c) {
        while (c instanceof ProxyCache) {
            c = ((ProxyCache<K, V>) c).getTargetCache();
        }
        return (AbstractCache<K, V>) c;
    }

    private record MonitoredCacheLoader<K, V>(Cache<K, V> cache, CacheLoader<K, V> delegate,
                                              Consumer<CacheEvent<K, V>> eventConsumer) implements CacheLoader<K, V> {

        @Override
        public V load(K key) throws Throwable {
            long startTime = System.currentTimeMillis();
            V value = null;
            CacheResp result = CacheResp.FAIL_WITHOUT_MSG;
            try {
                value = delegate.load(key);
                result = CacheResp.SUCCESS_WITHOUT_MSG;
                return value;
            } finally {
                long costTime = (System.currentTimeMillis() - startTime);
                CacheEvent<K, V> event = CacheEvent.createLoadEvent(cache, costTime, key, value, result);
                eventConsumer.accept(event);
            }
        }

        @Override
        public Map<? extends K, ? extends V> loadAll(Set<? extends K> keys) throws Throwable {
            long startTime = System.currentTimeMillis();
            Map<? extends K, ? extends V> map = null;
            CacheResp resp = CacheResp.FAIL_WITHOUT_MSG;
            try {
                map = delegate.loadAll(keys);
                resp = CacheResp.SUCCESS_WITHOUT_MSG;
                return map;
            } finally {
                long costTime = System.currentTimeMillis() - startTime; // 转换为毫秒
                CacheEvent<K, V> event = CacheEvent.createLoadAllEvent(cache, costTime, keys, map, resp);
                eventConsumer.accept(event);
            }
        }

        @Override
        public boolean banCacheUpdate() {
            return delegate.banCacheUpdate();
        }
    }

    private static class FunctionCacheLoader<K, V> implements CacheLoader<K, V> {
        private final Function<K, V> function;

        public FunctionCacheLoader(Function<K, V> function) {
            this.function = function;
        }

        @Override
        public V load(K key) throws Throwable {
            return function.apply(key);
        }
    }

    public static <K, V> CacheLoader<K, V> createProxyLoader(Cache<K, V> cache, CacheLoader<K, V> loader, Consumer<CacheEvent<K, V>> eventConsumer) {
        Objects.requireNonNull(cache, "cache cannot be null");
        Objects.requireNonNull(loader, "loader cannot be null");
        Objects.requireNonNull(eventConsumer, "eventConsumer cannot be null");

        // 检查是否已经是被包装过的 loader
        if (loader instanceof MonitoredCacheLoader) {
            return loader;
        }

        return new MonitoredCacheLoader<>(cache, loader, eventConsumer);
    }


    public static <K, V> CacheLoader<K, V> createProxyLoader(Cache<K, V> cache, Function<K, V> loader, Consumer<CacheEvent<K, V>> eventConsumer) {
        Objects.requireNonNull(cache, "cache cannot be null");
        Objects.requireNonNull(loader, "loader cannot be null");
        Objects.requireNonNull(eventConsumer, "eventConsumer cannot be null");

        // 如果已经是 CacheLoader，则调用另一个重载方法
        if (loader instanceof CacheLoader<K, V> cacheLoader) {
            return createProxyLoader(cache, cacheLoader, eventConsumer);
        }

        // 创建适配器，将 Function 转换为 CacheLoader
        CacheLoader<K, V> adapter = new FunctionCacheLoader<>(loader);

        return createProxyLoader(cache, adapter, eventConsumer);
    }
}
