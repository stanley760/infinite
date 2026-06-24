package io.adana.infinite.framework.cache.core.support;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheRespCode;
import io.adana.infinite.framework.cache.core.domain.response.MultiGetResp;
import io.adana.infinite.framework.cache.core.event.CacheEvent;
import io.adana.infinite.framework.cache.core.exception.CacheException;
import io.adana.infinite.framework.cache.core.executor.CacheExecutor;
import io.adana.infinite.framework.cache.core.function.CacheLoader;
import io.adana.infinite.framework.cache.core.function.CacheMonitor;
import io.adana.infinite.framework.cache.core.support.embedded.AbstractEmbeddedCache;
import io.adana.infinite.framework.cache.core.support.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Function;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description:
 * @date 2025-05-21 17:01
 * @version 1.0
 */
@Slf4j
public abstract class AbstractCache<K, V> implements Cache<K, V> {

    private volatile ConcurrentHashMap<Object, LoaderLock<V>> loaderMap;

    @Getter protected volatile boolean closed;

    private static final ReentrantLock REENTRANT_LOCK = new ReentrantLock();

    ConcurrentHashMap<Object, LoaderLock<V>> initOrGetLoaderMap() {
        if (loaderMap == null) {
            REENTRANT_LOCK.lock();
            try {
                if (loaderMap == null) {
                    loaderMap = new ConcurrentHashMap<>();
                }
            } finally {
                REENTRANT_LOCK.unlock();
            }
        }
        return loaderMap;
    }

    protected abstract CacheGetResp<V> operateGet(K key);

    protected abstract MultiGetResp<K, V> operateGetAll(Set<? extends K> keys);

    protected abstract CacheResp operatePut(
            K key, V value, long expireAfterWrite, TimeUnit timeUnit);

    protected abstract CacheResp operatePutIfAbsent(
            K key, V value, long expireAfterWrite, TimeUnit timeUnit);

    protected abstract CacheResp operatePutAll(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit);

    protected abstract CacheResp operateEvict(K key);

    protected abstract CacheResp operateEvictAll(Set<? extends K> keys);

    private void notifyMonitor(CacheEvent<K, V> e) {
        List<CacheMonitor<K, V>> monitors = config().getMonitors();
        for (CacheMonitor<K, V> m : monitors) {
            m.afterOperation(e);
        }
    }

    @Override
    public CacheGetResp<V> getWrapper(K key) {
        long t = System.currentTimeMillis();
        CacheGetResp<V> result;
        if (key == null) {
            result = new CacheGetResp<>(CacheRespCode.FAIL, CacheResp.MSG_ILLEGAL_ARGUMENT, null);
        } else {
            result = operateGet(key);
        }

        CacheEvent<K, V> event =
                CacheEvent.createGetEvent(this, System.currentTimeMillis() - t, key, result);
        notify(result, event);
        return result;
    }

    @Override
    public MultiGetResp<K, V> getAllWrapper(Set<? extends K> keys) {
        long t = System.currentTimeMillis();
        MultiGetResp<K, V> result;
        if (keys == null) {
            result = new MultiGetResp<>(CacheRespCode.FAIL, CacheResp.MSG_ILLEGAL_ARGUMENT, null);
        } else {
            result = operateGetAll(keys);
        }
        // 使用新的CacheEvent工厂方法
        CacheEvent<K, V> event =
                CacheEvent.createGetAllEvent(this, System.currentTimeMillis() - t, keys, result);
        notify(result, event);
        return result;
    }

    @Override
    public V computeIfAbsent(K key, Function<K, V> loader, boolean cacheNullValue) {
        return computeIfAbsentImpl(key, loader, cacheNullValue, 0, null, this);
    }

    @Override
    public V computeIfAbsent(
            K key,
            Function<K, V> loader,
            boolean cacheNullValue,
            long expireAfterWrite,
            TimeUnit timeUnit) {
        return computeIfAbsentImpl(key, loader, cacheNullValue, expireAfterWrite, timeUnit, this);
    }

    @Override
    public CacheResp putWrapper(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        long t = System.currentTimeMillis();
        CacheResp result;
        if (key == null) {
            result = CacheResp.FAIL_ILLEGAL_ARGUMENT;
        } else {
            result = operatePut(key, value, expireAfterWrite, timeUnit);
        }
        CacheEvent<K, V> event =
                CacheEvent.createPutEvent(this, System.currentTimeMillis() - t, key, value, result);
        notify(result, event);
        return result;
    }

    @Override
    public CacheResp putAllWrapper(
            Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit timeUnit) {
        long t = System.currentTimeMillis();
        CacheResp result;
        if (map == null) {
            result = CacheResp.FAIL_ILLEGAL_ARGUMENT;
        } else {
            result = operatePutAll(map, expireAfterWrite, timeUnit);
        }
        CacheEvent<K, V> event =
                CacheEvent.createPutAllEvent(this, System.currentTimeMillis() - t, map, result);
        notify(result, event);
        return result;
    }

    @Override
    public CacheResp evictWrapper(K key) {
        long t = System.currentTimeMillis();
        CacheResp result;
        if (key == null) {
            result = CacheResp.FAIL_ILLEGAL_ARGUMENT;
        } else {
            result = operateEvict(key);
        }
        CacheEvent<K, V> event =
                CacheEvent.createEvictEvent(this, System.currentTimeMillis() - t, key, result);
        notify(result, event);
        return result;
    }

    @Override
    public CacheResp evictAllWrapper(Set<? extends K> keys) {
        long t = System.currentTimeMillis();
        CacheResp result;
        if (keys == null) {
            result = CacheResp.FAIL_ILLEGAL_ARGUMENT;
        } else {
            result = operateEvictAll(keys);
        }
        CacheEvent<K, V> event =
                CacheEvent.createEvictAllEvent(this, System.currentTimeMillis() - t, keys, result);
        notify(result, event);
        return result;
    }

    @Override
    public CacheResp putIfAbsentWrapper(K key, V value, long expireAfterWrite, TimeUnit timeUnit) {
        long t = System.currentTimeMillis();
        CacheResp result;
        if (key == null) {
            result = CacheResp.FAIL_ILLEGAL_ARGUMENT;
        } else {
            result = operatePutIfAbsent(key, value, expireAfterWrite, timeUnit);
        }
        CacheEvent<K, V> event =
                CacheEvent.createPutEvent(this, System.currentTimeMillis() - t, key, value, result);
        notify(result, event);
        return result;
    }

    @Override
    public void close() {
        this.closed = true;
    }

    public void notify(CacheEvent<K, V> e) {
        notifyMonitor(e);
    }

    private void notify(CacheResp r, CacheEvent<K, V> e) {
        CompletionStage<?> f = r.future();
        if (f.toCompletableFuture().isDone()) {
            notifyMonitor(e);
        } else {
            f.thenRunAsync(() -> notifyMonitor(e), CacheExecutor.defaultExecutor());
        }
    }

    public static <K, V> V computeIfAbsentImpl(
            K key,
            Function<K, V> loader,
            boolean cacheNull,
            long expireAfterWrite,
            TimeUnit timeUnit,
            Cache<K, V> cache) {
        AbstractCache<K, V> abstractCache = CacheUtil.getAbstractCache(cache);
        CacheLoader<K, V> newLoader =
                CacheUtil.createProxyLoader(cache, loader, abstractCache::notify);
        CacheGetResp<V> r;
        if (cache instanceof RefreshCache<K, V> refreshCache) {
            r = refreshCache.getWrapper(key);
            refreshCache.createUpdateRefreshTask(key, newLoader);
        } else {
            r = cache.getWrapper(key);
        }
        if (r.isSuccess()) {
            return r.getValue();
        } else {
            Consumer<V> cacheUpdater =
                    (loadedValue) -> {
                        if (needUpdate(loadedValue, cacheNull, newLoader)) {
                            if (timeUnit != null) {
                                cache.putWrapper(key, loadedValue, expireAfterWrite, timeUnit)
                                        .waitForResult();
                            } else {
                                cache.putWrapper(key, loadedValue).waitForResult();
                            }
                        }
                    };

            V loadedValue;
            if (cache.config().isCachePenetrationProtect()) {
                loadedValue =
                        synchronizedLoad(
                                cache.config(), abstractCache, key, newLoader, cacheUpdater);
            } else {
                loadedValue = newLoader.apply(key);
                cacheUpdater.accept(loadedValue);
            }

            return loadedValue;
        }
    }

    public static <K, V> V synchronizedLoad(
            CacheConfig<K, V> config,
            AbstractCache<K, V> abstractCache,
            K key,
            Function<K, V> newLoader,
            Consumer<V> cacheUpdater) {
        ConcurrentHashMap<Object, LoaderLock<V>> loaderMap = abstractCache.initOrGetLoaderMap();
        Object lockKey = buildLoaderLockKey(abstractCache, key);
        while (true) {
            boolean[] create = new boolean[1];
            LoaderLock<V> ll =
                    loaderMap.computeIfAbsent(
                            lockKey,
                            (unusedKey) -> {
                                create[0] = true;
                                LoaderLock<V> loaderLock = new LoaderLock<>();
                                loaderLock.signal = new CountDownLatch(1);
                                loaderLock.loaderThread = Thread.currentThread();
                                return loaderLock;
                            });
            if (create[0] || ll.loaderThread == Thread.currentThread()) {
                try {
                    CacheGetResp<V> getResult = abstractCache.getWrapper(key);
                    if (getResult.isSuccess()) {
                        ll.success = true;
                        ll.value = getResult.getValue();
                        return getResult.getValue();
                    } else {
                        V loadedValue = newLoader.apply(key);
                        ll.success = true;
                        ll.value = loadedValue;
                        cacheUpdater.accept(loadedValue);
                        return loadedValue;
                    }
                } finally {
                    if (create[0]) {
                        ll.signal.countDown();
                        loaderMap.remove(lockKey);
                    }
                }
            } else {
                try {
                    Duration timeout = config.getPenetrationProtectTimeout();
                    if (timeout == null) {
                        ll.signal.await();
                    } else {
                        boolean ok = ll.signal.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
                        if (!ok) {
                            log.info("loader wait timeout:{}", timeout);
                            return newLoader.apply(key);
                        }
                    }
                } catch (InterruptedException e) {
                    log.warn("loader wait interrupted");
                    return newLoader.apply(key);
                }
                if (ll.success) {
                    return ll.value;
                }
            }
        }
    }

    private static <K, V> boolean needUpdate(
            V loadedValue, boolean cacheNull, Function<K, V> loader) {
        if (loadedValue == null && !cacheNull) {
            return false;
        }
        return !(loader instanceof CacheLoader) || !((CacheLoader<K, V>) loader).banCacheUpdate();
    }

    private static <K, V> Object buildLoaderLockKey(Cache<K, V> c, K key) {
        switch (c.getClass().getSimpleName()) {
            case "AbstractEmbeddedCache":
                AbstractEmbeddedCache<K, V> embeddedCache = (AbstractEmbeddedCache<K, V>) c;
                return embeddedCache.buildKey(key);
            case "AbstractExternalCache":
                AbstractExternalCache<K, V> externalCache = (AbstractExternalCache<K, V>) c;
                byte[] bytes = externalCache.buildKey(key);
                return ByteBuffer.wrap(bytes);
            case "MultiLevelCache":
                MultiLevelCache<K, V> multiLevelCache = (MultiLevelCache<K, V>) c;
                c = multiLevelCache.getCaches()[0];
                return buildLoaderLockKey(c, key);
            case "ProxyCache":
                ProxyCache<K, V> proxyCache = (ProxyCache<K, V>) c;
                c = proxyCache.getTargetCache();
                return buildLoaderLockKey(c, key);
            default:
                throw new CacheException("impossible");
        }
    }

    static class LoaderLock<V> {
        CountDownLatch signal;
        Thread loaderThread;
        volatile boolean success;
        volatile V value;
    }
}
