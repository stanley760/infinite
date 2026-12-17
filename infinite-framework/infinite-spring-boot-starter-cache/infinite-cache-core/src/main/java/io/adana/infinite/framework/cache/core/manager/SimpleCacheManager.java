package io.adana.infinite.framework.cache.core.manager;

import static io.adana.infinite.framework.cache.core.constant.CacheConstant.DEFAULT_CACHE_NULL_VALUE;

import io.adana.infinite.framework.cache.core.builder.MultiLevelCacheBuilder;
import io.adana.infinite.framework.cache.core.domain.enums.CacheType;
import io.adana.infinite.framework.cache.core.factory.CacheFactory;
import io.adana.infinite.framework.cache.core.factory.LocalCacheFactory;
import io.adana.infinite.framework.cache.core.factory.RemoteCacheFactory;
import io.adana.infinite.framework.cache.core.function.CacheLoader;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.LoadingCache;
import io.adana.infinite.framework.cache.core.support.RefreshCache;
import io.adana.infinite.framework.cache.core.template.CacheBuilderTemplate;
import io.adana.infinite.framework.cache.core.template.CacheMonitorInstaller;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
 * the implements class of CacheManager
 *
 * @author stanley
 * @date 2025-05-22 17:32
 * @version 1.0
 */
@Slf4j
public class SimpleCacheManager<K, V> implements CacheManager<K, V>, AutoCloseable {

    private final ConcurrentHashMap<String, ConcurrentHashMap<String, Cache<K, V>>> caches =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, BroadcastManager<K, V>> broadcastManagers =
            new ConcurrentHashMap<>();

    private final Map<CacheType, CacheFactory<K, V>> factoryMap;

    @Setter @Getter private CacheBuilderTemplate<K, V> cacheBuilderTemplate;

    public SimpleCacheManager(CacheBuilderTemplate<K, V> cacheBuilderTemplate) {
        this.cacheBuilderTemplate = cacheBuilderTemplate;
        this.factoryMap =
                Map.of(
                        CacheType.LOCAL, new LocalCacheFactory<>(cacheBuilderTemplate),
                        CacheType.REMOTE, new RemoteCacheFactory<>(cacheBuilderTemplate));
    }

    private ConcurrentHashMap<String, Cache<K, V>> getCachesByGroup(String group) {
        return caches.computeIfAbsent(group, (key) -> new ConcurrentHashMap<>());
    }

    @Override
    public Cache<K, V> getCache(String group, String cacheName) {
        ConcurrentHashMap<String, Cache<K, V>> groupMap = getCachesByGroup(group);
        return groupMap.get(cacheName);
    }

    @Override
    public Map<String, Map<String, Cache<K, V>>> getAllCaches() {
        Map<String, Map<String, Cache<K, V>>> snapshot = new java.util.HashMap<>();
        caches.forEach((group, groupMap) -> snapshot.put(group, Map.copyOf(groupMap)));
        return Map.copyOf(snapshot);
    }

    @Override
    public void putCache(String group, String cacheName, Cache<K, V> cache) {
        ConcurrentHashMap<String, Cache<K, V>> groupMap = getCachesByGroup(group);
        groupMap.put(cacheName, cache);
    }

    @Override
    public BroadcastManager<K, V> getBroadcastManager(String group) {
        return broadcastManagers.get(group);
    }

    @Override
    public void putBroadcastManager(String group, BroadcastManager<K, V> broadcastManager) {
        broadcastManagers.put(group, broadcastManager);
    }

    @Override
    public Cache<K, V> getOrCreateCache(QuickJavaConfig config) {
        if (cacheBuilderTemplate == null) {
            throw new IllegalStateException("cacheBuilderTemplate not set");
        }
        Objects.requireNonNull(config.getGroupName(), "groupName must be set");
        Objects.requireNonNull(config.getName(), "name must be set");
        ConcurrentHashMap<String, Cache<K, V>> map = getCachesByGroup(config.getGroupName());
        Cache<K, V> c = map.get(config.getName());
        if (c != null) {
            return c;
        }
        return map.computeIfAbsent(config.getName(), n -> create(config));
    }

    @SuppressWarnings("resource")
    private Cache<K, V> create(QuickJavaConfig config) {

        CacheFactory<K, V> remoteFactory = factoryMap.get(CacheType.REMOTE);
        CacheFactory<K, V> localFactory = factoryMap.get(CacheType.LOCAL);

        CacheType cacheType = Objects.requireNonNullElse(config.getCacheType(), CacheType.REMOTE);
        Cache<K, V> cache =
                switch (cacheType) {
                    case LOCAL -> localFactory.createCache(config);
                    case REMOTE -> remoteFactory.createCache(config);
                    default -> {
                        Cache<K, V> local = localFactory.createCache(config);
                        Cache<K, V> remote = remoteFactory.createCache(config);

                        boolean useExpireOfSubCache = config.getLocalExpire() != null;
                        yield MultiLevelCacheBuilder.createMultiLevelCacheBuilder()
                                .expireAfterWrite(
                                        remote.config().getExpireAfterWriteIn(),
                                        TimeUnit.MILLISECONDS)
                                .addCache(local, remote)
                                .useExpireOfSubCache(useExpireOfSubCache)
                                .cacheNullValue(
                                        config.getCacheNullValue() != null
                                                ? config.getCacheNullValue()
                                                : DEFAULT_CACHE_NULL_VALUE)
                                .buildCache();
                    }
                };

        if (config.getRefreshPolicy() != null) {
            cache = new RefreshCache<>(cache);
        } else if (config.getLoader() != null) {
            cache = new LoadingCache<>(cache);
        }
        cache.config().setRefreshPolicy(config.getRefreshPolicy());
        cache.config().setLoader((CacheLoader<K, V>) config.getLoader());

        boolean protect =
                config.getPenetrationProtect() != null
                        ? config.getPenetrationProtect()
                        : cacheBuilderTemplate.isPenetrationProtect();
        cache.config().setCachePenetrationProtect(protect);
        cache.config().setPenetrationProtectTimeout(config.getPenetrationProtectTimeout());

        for (CacheMonitorInstaller<K, V> i : cacheBuilderTemplate.getCacheMonitorInstallers()) {
            i.addMonitors(this, cache, config);
        }
        return cache;
    }

    @Override
    public void close() throws Exception {
        broadcastManagers.forEach(
                (area, bm) -> {
                    try {
                        bm.close();
                    } catch (Exception e) {
                        log.error("error during close broadcast manager", e);
                    }
                });
        broadcastManagers.clear();
        caches.forEach(
                (group, groupMap) ->
                        groupMap.forEach(
                                (cacheName, cache) -> {
                                    try {
                                        cache.close();
                                    } catch (Exception e) {
                                        log.error("error during close Cache", e);
                                    }
                                }));
        caches.clear();
    }
}
