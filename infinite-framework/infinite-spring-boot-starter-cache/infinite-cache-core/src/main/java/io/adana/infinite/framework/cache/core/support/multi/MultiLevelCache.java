package io.adana.infinite.framework.cache.core.support.multi;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.domain.response.*;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.support.AbstractCache;
import io.adana.infinite.framework.cache.core.support.Cache;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import lombok.Getter;

/**
 * combine with embedded cache and external cache, and it gets a multi-level cache.
 *
 * @author stanley
 * @date 2025-05-28 15:51
 * @version 1.0
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class MultiLevelCache<K, V> extends AbstractCache<K, V> {

    @Getter private final Cache[] caches;

    private final MultiLevelCacheConfig<K, V> config;

    public MultiLevelCache(MultiLevelCacheConfig<K, V> cacheConfig) throws CacheConfigException {
        this.config = cacheConfig;
        this.caches = cacheConfig.getCaches().toArray(new Cache[] {});
        checkCaches();
    }

    private void checkCaches() {
        if (caches == null || caches.length == 0) {
            throw new IllegalArgumentException();
        }
        for (Cache c : caches) {
            if (c.config().getLoader() != null) {
                throw new CacheConfigException(
                        "Loader on sub cache is not allowed, set the loader into MultiLevelCache.");
            }
        }
    }

    @Override
    protected CacheGetResp<V> operateGet(K key) {
        for (int i = 0; i < caches.length; i++) {
            Cache cache = caches[i];
            CacheGetResp<V> result = cache.getWrapper(key);
            if (result.isSuccess()) {
                CacheValueHolder<V> holder = unwrapHolder(result.getHolder());
                checkResultAndFillUpperCache(key, i, holder);
                return new CacheGetResp<>(CacheRespCode.SUCCESS, null, holder);
            }
        }
        return CacheGetResp.notExists();
    }

    private CacheValueHolder<V> unwrapHolder(CacheValueHolder<V> h) {
        // if @Cached or @CacheCache change type from REMOTE to BOTH (or from BOTH to REMOTE),
        // during the dev/publish process, the value type which different application server put
        // into cache server will be different
        // (CacheValueHolder<V> and CacheValueHolder<CacheValueHolder<V>>, respectively).
        // So we need correct the problem at here and in CacheGetResult.
        Objects.requireNonNull(h);
        if (h.getValue() instanceof CacheValueHolder) {
            return (CacheValueHolder<V>) h.getValue();
        } else {
            return h;
        }
    }

    private void checkResultAndFillUpperCache(K key, int i, CacheValueHolder<V> h) {
        Objects.requireNonNull(h);
        long currentExpire = h.getExpireTime();
        long now = System.currentTimeMillis();
        if (now <= currentExpire) {
            if (config.isUseExpireOfSubCache()) {
                operatePutBatch(i, key, h.getValue(), 0, null);
            } else {
                long restTtl = currentExpire - now;
                if (restTtl > 0) {
                    operatePutBatch(i, key, h.getValue(), restTtl, TimeUnit.MILLISECONDS);
                }
            }
        }
    }

    private void operatePutBatch(int lastIndex, K key, V value, long expire, TimeUnit timeUnit) {
        CompletableFuture<DataResp> future = CompletableFuture.completedFuture(null);
        for (int i = 0; i < lastIndex; i++) {
            Cache cache = caches[i];
            CacheResp r;
            if (timeUnit == null) {
                r = cache.putWrapper(key, value);
            } else {
                r = cache.putWrapper(key, value, expire, timeUnit);
            }
            future = combine(future, r);
        }
    }

    private CompletableFuture<DataResp> combine(
            CompletableFuture<DataResp> future, CacheResp result) {
        return future.thenCombine(
                result.future(),
                (d1, d2) -> {
                    if (d1 == null) {
                        return d2;
                    }
                    if (d1.getResultCode() != d2.getResultCode()) {
                        return new DataResp(CacheRespCode.PART_SUCCESS, null, null);
                    }
                    return d1;
                });
    }

    @Override
    protected MultiGetResp<K, V> operateGetAll(Set<? extends K> keys) {
        HashMap<K, CacheGetResp<V>> resultMap = new HashMap<>();
        Set<K> restKeys = new HashSet<>(keys);
        for (int i = 0; i < caches.length; i++) {
            if (restKeys.isEmpty()) {
                break;
            }
            Cache<K, CacheValueHolder<V>> c = caches[i];
            MultiGetResp<K, CacheValueHolder<V>> allResult = c.getAllWrapper(restKeys);
            if (allResult.isSuccess() && allResult.getValues() != null) {
                for (Map.Entry<K, CacheGetResp<CacheValueHolder<V>>> en :
                        allResult.getValues().entrySet()) {
                    K key = en.getKey();
                    CacheGetResp result = en.getValue();
                    if (result.isSuccess()) {
                        CacheValueHolder<V> holder = unwrapHolder(result.getHolder());
                        checkResultAndFillUpperCache(key, i, holder);
                        resultMap.put(key, new CacheGetResp(CacheRespCode.SUCCESS, null, holder));
                        restKeys.remove(key);
                    }
                }
            }
        }
        for (K k : restKeys) {
            resultMap.put(k, CacheGetResp.notExists());
        }
        return new MultiGetResp<>(CacheRespCode.SUCCESS, null, resultMap);
    }

    @Override
    public CacheResp putWrapper(K key, V value) {
        if (config.isUseExpireOfSubCache()) {
            return super.putWrapper(key, value, 0, null);
        } else {
            return super.putWrapper(
                    key, value, config().getExpireAfterWriteIn(), TimeUnit.MILLISECONDS);
        }
    }

    @Override
    public CacheResp putAllWrapper(Map<? extends K, ? extends V> map) {
        if (config.isUseExpireOfSubCache()) {
            return super.putAllWrapper(map, 0, null);
        } else {
            return super.putAllWrapper(
                    map, config().getExpireAfterWriteIn(), TimeUnit.MILLISECONDS);
        }
    }

    @Override
    protected CacheResp operatePut(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        // 逐级写入子缓存（与 operatePutAll 一致）。
        // 注意：此处不能回调自身的 putWrapper —— AbstractCache.putWrapper 会再次分派到
        // operatePut，形成无限递归（StackOverflowError）。
        CompletableFuture<DataResp> future = CompletableFuture.completedFuture(null);
        for (Cache c : caches) {
            CacheResp r;
            if (config.isUseExpireOfSubCache()) {
                r = c.putWrapper(key, value);
            } else {
                r = c.putWrapper(key, value, expireAfterWrite, timeUnit);
            }
            future = combine(future, r);
        }
        return new CacheResp(future);
    }

    @Override
    protected CacheResp operatePutIfAbsent(
            K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        throw new UnsupportedOperationException(
                "operatePutIfAbsent is not supported by MultiLevelCache");
    }

    @Override
    public boolean putIfAbsent(K key, V value) {
        throw new UnsupportedOperationException("putIfAbsent is not supported by MultiLevelCache");
    }

    @Override
    public boolean putIfAbsent(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        throw new UnsupportedOperationException("putIfAbsent is not supported by MultiLevelCache");
    }

    @Override
    protected CacheResp operatePutAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        CompletableFuture<DataResp> future = CompletableFuture.completedFuture(null);
        for (Cache c : caches) {
            CacheResp r;
            if (timeUnit == null) {
                r = c.putAllWrapper(map);
            } else {
                r = c.putAllWrapper(map, expireAfterWrite, timeUnit);
            }
            future = combine(future, r);
        }
        return new CacheResp(future);
    }

    @Override
    protected CacheResp operateEvict(K key) {
        CompletableFuture<DataResp> future = CompletableFuture.completedFuture(null);
        for (Cache cache : caches) {
            CacheResp r = cache.evictWrapper(key);
            future = combine(future, r);
        }
        return new CacheResp(future);
    }

    @Override
    protected CacheResp operateEvictAll(Set<? extends K> keys) {
        CompletableFuture<DataResp> future = CompletableFuture.completedFuture(null);
        for (Cache cache : caches) {
            CacheResp r = cache.evictAllWrapper(keys);
            future = combine(future, r);
        }
        return new CacheResp(future);
    }

    @Override
    public <T> T unwrap(Class<T> clazz) {
        Objects.requireNonNull(clazz);
        for (Cache cache : caches) {
            try {
                T obj = (T) cache.unwrap(clazz);
                if (obj != null) {
                    return obj;
                }
            } catch (IllegalArgumentException e) {
                // ignore
            }
        }
        throw new IllegalArgumentException(clazz.getName());
    }

    @Override
    public CacheConfig<K, V> config() {
        return config;
    }

    @Override
    public void close() {
        super.close();
        for (Cache c : caches) {
            c.close();
        }
    }
}
