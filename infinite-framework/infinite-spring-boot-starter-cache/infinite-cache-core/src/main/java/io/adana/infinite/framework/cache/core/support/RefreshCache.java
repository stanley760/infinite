package io.adana.infinite.framework.cache.core.support;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.decorator.AbstractCacheDecorator;
import io.adana.infinite.framework.cache.core.domain.enums.RefreshPolicy;
import io.adana.infinite.framework.cache.core.domain.response.CacheGetResp;
import io.adana.infinite.framework.cache.core.domain.response.CacheRespCode;
import io.adana.infinite.framework.cache.core.event.CacheEvent;
import io.adana.infinite.framework.cache.core.exception.CacheException;
import io.adana.infinite.framework.cache.core.executor.CacheExecutor;
import io.adana.infinite.framework.cache.core.function.CacheLoader;
import io.adana.infinite.framework.cache.core.strategy.CacheLoadingStrategy;
import io.adana.infinite.framework.cache.core.strategy.SimpleCacheLoadingStrategy;
import io.adana.infinite.framework.cache.core.support.embedded.AbstractEmbeddedCache;
import io.adana.infinite.framework.cache.core.support.external.AbstractExternalCache;
import io.adana.infinite.framework.cache.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description: 异步编排实现缓存刷新
 * @date 2025-05-22 11:25
 * @version 1.0
 */
@Slf4j
@SuppressWarnings({"unchecked", "rawtypes"})
public class RefreshCache<K, V> extends AbstractCacheDecorator<K, V> {

    public static final byte[] LOCK_KEY_SUFFIX = "_#RL#".getBytes();
    public static final byte[] TIMESTAMP_KEY_SUFFIX = "_#TS#".getBytes();
    private final ConcurrentHashMap<Object, ScheduledFuture<?>> taskMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Object, Long> lastAccessTimeMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Object, ScheduledFuture<?>> delayedTaskMap =
            new ConcurrentHashMap<>();
    private final boolean multiLevelCache;
    @Setter protected CacheLoadingStrategy<K, V> loadingStrategy;
    protected CacheConfig<K, V> config;
    protected Consumer<CacheEvent<K, V>> eventConsumer;

    public RefreshCache(Cache<K, V> cache) {
        super(cache);
        this.config = config();
        this.eventConsumer = CacheUtil.getAbstractCache(cache)::notify;
        this.loadingStrategy = new SimpleCacheLoadingStrategy<>(eventConsumer);
        this.multiLevelCache = isMultiLevelCache();
    }

    private boolean isMultiLevelCache() {
        Cache<K, V> c = getTargetCache();
        while (c instanceof ProxyCache) {
            c = ((ProxyCache) c).getTargetCache();
        }
        return c instanceof MultiLevelCache;
    }

    private Object getTaskId(K key) {
        try (Cache<K, V> c = concreteCache()) {
            if (c instanceof AbstractEmbeddedCache) {
                return ((AbstractEmbeddedCache<K, V>) c).buildKey(key);
            } else if (c instanceof AbstractExternalCache) {
                byte[] bs = ((AbstractExternalCache<K, V>) c).buildKey(key);
                return ByteBuffer.wrap(bs);
            } else {
                log.error("can't getTaskId from {}", c.getClass());
                return null;
            }
        }
    }

    protected Cache concreteCache() {
        Cache c = getTargetCache();
        while (true) {
            if (c instanceof ProxyCache) {
                c = ((ProxyCache) c).getTargetCache();
            } else if (c instanceof MultiLevelCache) {
                Cache[] caches = ((MultiLevelCache) c).getCaches();
                c = caches[caches.length - 1];
            } else {
                return c;
            }
        }
    }

    protected void createUpdateRefreshTask(K key, CacheLoader<K, V> loader) {
        RefreshPolicy refreshPolicy = config.getRefreshPolicy();
        if (refreshPolicy == null) {
            return;
        }
        long refreshMillis = refreshPolicy.getRefreshTime();
        if (refreshMillis > 0) {
            Object taskId = getTaskId(key);
            taskMap.computeIfAbsent(
                    taskId,
                    tid -> {
                        log.debug("add refresh task. interval={}, key={}", refreshMillis, key);
                        CacheLoader<K, V> l = loader == null ? config.getLoader() : loader;
                        Runnable refreshTask = () -> refreshAsync(key, l, taskId);
                        return CacheExecutor.heavyIOExecutor()
                                .scheduleWithFixedDelay(
                                        refreshTask,
                                        refreshMillis,
                                        refreshMillis,
                                        TimeUnit.MILLISECONDS);
                    });
            assert taskId != null;
            lastAccessTimeMap.put(taskId, System.currentTimeMillis());
        }
    }

    protected void stopRefresh() {
        taskMap.forEach(
                (key, future) -> {
                    log.debug("stop refresh: {}", key);
                    future.cancel(false);
                });
        taskMap.clear();
        lastAccessTimeMap.clear();
    }

    @Override
    public void close() {
        stopRefresh();
        delayedTaskMap.forEach((key, future) -> future.cancel(false));
        delayedTaskMap.clear();
        super.close();
    }

    @Override
    public V get(K key) {
        if (config.getRefreshPolicy() != null && config.getLoader() != null) {
            createUpdateRefreshTask(key, null);
        }
        return loadingStrategy.loadValue(key, config.getLoader(), this);
    }

    @Override
    public Map<K, V> getAll(Set<? extends K> keys) {
        if (config.getRefreshPolicy() != null && config.getLoader() != null) {
            for (K key : keys) {
                createUpdateRefreshTask(key, null);
            }
        }
        return loadingStrategy.loadValues(keys, config.getLoader(), this);
    }

    @Override
    public V computeIfAbsent(K key, Function<K, V> loader) {
        return computeIfAbsent(key, loader, config().isCacheNullValue());
    }

    @Override
    public V computeIfAbsent(K key, Function<K, V> loader, boolean cacheNull) {
        return AbstractCache.computeIfAbsentImpl(key, loader, cacheNull, 0, null, this);
    }

    @Override
    public V computeIfAbsent(
            K key,
            Function<K, V> loader,
            boolean cacheNull,
            long expireAfterWrite,
            TimeUnit timeUnit) {
        return AbstractCache.computeIfAbsentImpl(
                key, loader, cacheNull, expireAfterWrite, timeUnit, this);
    }

    protected void refreshAsync(K key, CacheLoader<K, V> loader, Object taskId) {
        try {
            if (loader == null) {
                cancelTask(taskId);
                return;
            }

            long now = System.currentTimeMillis();
            RefreshPolicy refreshPolicy = config.getRefreshPolicy();
            long stopRefreshAfterLastAccessMillis = refreshPolicy.getExpireRefreshAfterLastAccess();

            if (stopRefreshAfterLastAccessMillis > 0) {
                Long lastAccessTime = lastAccessTimeMap.get(taskId);
                if (lastAccessTime != null
                        && lastAccessTime + stopRefreshAfterLastAccessMillis < now) {
                    log.debug("cancel refresh: {}", key);
                    cancelTask(taskId);
                    return;
                }
            }

            log.debug("refresh key: {}", key);
            Cache concreteCache = concreteCache();

            if (concreteCache instanceof AbstractExternalCache) {
                externalLoad(key, loader, concreteCache, now);
            } else {
                load(key, loader);
            }
        } catch (Throwable e) {
            log.error("refresh error: key={}", key, e);
        }
    }

    private void cancelTask(Object taskId) {
        taskMap.computeIfPresent(
                taskId,
                (k, future) -> {
                    future.cancel(false);
                    return null;
                });
        lastAccessTimeMap.remove(taskId);
    }

    private void load(K key, CacheLoader<K, V> loader) throws Throwable {
        CacheLoader<K, V> proxiedLoader = CacheUtil.createProxyLoader(this, loader, eventConsumer);
        V v = proxiedLoader.load(key);
        if (loadingStrategy.needUpdate(v, proxiedLoader, this)) {
            this.put(key, v);
        }
    }

    private void externalLoad(
            K key,
            CacheLoader<K, V> loader,
            Cache<byte[], String> concreteCache,
            long currentTime) {
        AbstractExternalCache externalCache = (AbstractExternalCache) concreteCache;
        byte[] newKey = externalCache.buildKey(key);
        byte[] lockKey = combine(newKey, LOCK_KEY_SUFFIX);
        long loadTimeOut = config.getRefreshPolicy().getRefreshLockTimeout();
        long refreshMillis = config.getRefreshPolicy().getRefreshTime();
        byte[] timestampKey = combine(newKey, TIMESTAMP_KEY_SUFFIX);

        // Check if refresh is needed
        CacheGetResp<String> refreshTimeResult = concreteCache.getWrapper(timestampKey);
        boolean shouldLoad = false;
        if (refreshTimeResult.isSuccess()) {
            shouldLoad =
                    currentTime >= Long.parseLong(refreshTimeResult.getValue()) + refreshMillis;
        } else if (refreshTimeResult.getResultCode() == CacheRespCode.NOT_EXISTS) {
            shouldLoad = true;
        }

        if (!shouldLoad) {
            if (multiLevelCache) {
                refreshUpperCaches(key);
            }
            return;
        }

        Runnable loadTask =
                () -> {
                    try {
                        load(key, loader);
                        // Update timestamp
                        concreteCache.put(timestampKey, String.valueOf(System.currentTimeMillis()));
                    } catch (Throwable e) {
                        throw new CacheException("refresh error", e);
                    }
                };
        boolean lockSuccess =
                concreteCache.tryLockAndRun(lockKey, loadTimeOut, TimeUnit.MILLISECONDS, loadTask);
        if (!lockSuccess && multiLevelCache) {
            Object taskId = getTaskId(key);
            ScheduledFuture<?> delayedFuture =
                    CacheExecutor.heavyIOExecutor()
                            .schedule(
                                    () -> refreshUpperCaches(key),
                                    (long) (0.2 * refreshMillis),
                                    TimeUnit.MILLISECONDS);
            assert taskId != null;
            delayedTaskMap.put(taskId, delayedFuture);
        }
    }

    private void refreshUpperCaches(K key) {
        MultiLevelCache<K, V> targetCache = (MultiLevelCache<K, V>) getTargetCache();
        Cache[] caches = targetCache.getCaches();
        int len = caches.length;

        CacheGetResp cacheGetResult = caches[len - 1].getWrapper(key);
        if (!cacheGetResult.isSuccess()) {
            return;
        }
        for (int i = 0; i < len - 1; i++) {
            caches[i].putWrapper(key, cacheGetResult.getValue());
        }
    }

    protected byte[] combine(byte[] bs1, byte[] bs2) {
        byte[] newArray = Arrays.copyOf(bs1, bs1.length + bs2.length);
        System.arraycopy(bs2, 0, newArray, bs1.length, bs2.length);
        return newArray;
    }
}
