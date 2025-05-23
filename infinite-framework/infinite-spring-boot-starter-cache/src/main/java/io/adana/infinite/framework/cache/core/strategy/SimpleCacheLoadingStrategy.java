package io.adana.infinite.framework.cache.core.strategy;

import io.adana.infinite.framework.cache.core.cache.AbstractCache;
import io.adana.infinite.framework.cache.core.cache.Cache;
import io.adana.infinite.framework.cache.core.event.CacheEvent;
import io.adana.infinite.framework.cache.core.exception.CacheInvokeException;
import io.adana.infinite.framework.cache.core.function.CacheLoader;
import io.adana.infinite.framework.cache.core.response.CacheRespCode;
import io.adana.infinite.framework.cache.core.response.MultiGetResp;
import io.adana.infinite.framework.cache.core.util.CacheUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-21 16:51
 * @version: 1.0
 */
public class SimpleCacheLoadingStrategy<K, V> implements CacheLoadingStrategy<K, V> {

    protected Consumer<CacheEvent<K, V>> eventConsumer;

    public SimpleCacheLoadingStrategy(Consumer<CacheEvent<K, V>> eventConsumer) {
        this.eventConsumer = eventConsumer;
    }

    @Override
    public V loadValue(K key, CacheLoader<K, V> loader, Cache<K, V> cache) {
        if (loader != null) {
            return AbstractCache.computeIfAbsentImpl(key, loader, cache.config().isCacheNullValue(),
                    0, null, cache);
        } else {
            return cache.get(key);
        }
    }

    @Override
    public Map<K, V> loadValues(Set<? extends K> keys, CacheLoader<K, V> loader, Cache<K, V> cache) {
        Objects.requireNonNull(keys, "keys cannot be null");
        if (loader == null) {
            return cache.getAll(keys);
        }

        MultiGetResp<K, V> r = cache.getAllWrapper(keys);
        Map<K, V> kvMap;
        if (r.isSuccess() || r.getResultCode() == CacheRespCode.PART_SUCCESS) {
            kvMap = r.unwrapValues();
        } else {
            kvMap = new HashMap<>();
        }
        Set<? extends K> keysNeedLoad = keys.stream().filter(k -> !kvMap.containsKey(k)).collect(Collectors.toSet());

        if (!cache.config().isCachePenetrationProtect()) {
            return batchLoad(kvMap, keysNeedLoad, loader, cache);
        } else {
            return protectLoad(loader, cache, keysNeedLoad, kvMap);
        }
    }

    private Map<K, V> protectLoad(CacheLoader<K, V> loader, Cache<K, V> cache, Set<? extends K> keysNeedLoad, Map<K, V> kvMap) {
        AbstractCache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        loader = CacheUtil.createProxyLoader(cache, loader, eventConsumer);
        for(K key : keysNeedLoad) {
            Consumer<V> cacheUpdater = (v) -> {
                if(needUpdate(v, cache.config().getLoader(), cache)) {
                    cache.putWrapper(key, v);
                }
            };
            V v = AbstractCache.synchronizedLoad(cache.config(), abstractCache, key, loader, cacheUpdater);
            kvMap.put(key, v);
        }
        return kvMap;
    }

    private Map<K, V> batchLoad(Map<K, V> kvMap, Set<? extends K> keysNeedLoad, CacheLoader<K, V> loader, Cache<K, V> cache) {
        try {
            if (eventConsumer != null) {
                loader = CacheUtil.createProxyLoader(cache, loader, eventConsumer);
            }
            Map<? extends K, ? extends V> loadResult = loader.loadAll(keysNeedLoad);

            Map<K, V> updateValues = new HashMap<>();
            for (K k : loadResult.keySet()) {
                V v = updateValues.get(k);
                if (needUpdate(v, loader,cache)) {
                    updateValues.put(k, v);
                }
            }
            // batch put
            if (!updateValues.isEmpty()) {
                cache.putAllWrapper(updateValues);
            }
            kvMap.putAll(loadResult);
            return kvMap;
        } catch (Throwable e) {
            throw new CacheInvokeException(e);
        }
    }

    protected boolean needUpdate(V loadedValue, CacheLoader<K, V> loader, Cache<K, V> cache) {
        if (loadedValue == null && !cache.config().isCacheNullValue()) {
            return false;
        }
        return !loader.banCacheUpdate();
    }
}
