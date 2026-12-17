package io.adana.infinite.framework.cache.core.template;

import io.adana.infinite.framework.cache.core.lifecycle.Lifecycle;
import io.adana.infinite.framework.cache.core.lifecycle.LifecycleManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.manager.DefaultMetricsManager;
import io.adana.infinite.framework.cache.core.metric.StatInfo;
import io.adana.infinite.framework.cache.core.monitor.DefaultCacheMonitor;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * @author stanley
 * @description:
 * @date 2025-06-13 10:58
 * @version 1.0
 */
public class MetricsMonitorInstaller<K, V> implements CacheMonitorInstaller<K, V>, Lifecycle {
    private final Consumer<StatInfo> metricsCallback;
    private final Duration interval;

    private DefaultMetricsManager<K, V> metricsManager;

    private final LifecycleManager lifecycleManager;

    public MetricsMonitorInstaller(Consumer<StatInfo> metricsCallback, Duration interval) {
        this.metricsCallback = metricsCallback;
        this.interval = interval;
        this.lifecycleManager = new LifecycleManager(this::doInit, this::doShutdown);
    }

    @Override
    public void init() {
        lifecycleManager.init();
    }

    @Override
    public void shutdown() {
        lifecycleManager.shutdown();
    }

    @Override
    public boolean isInitialized() {
        return lifecycleManager.isInitialized();
    }

    @Override
    public boolean isShutdown() {
        return lifecycleManager.isShutdown();
    }

    private void doInit() {
        if (metricsCallback != null && interval != null) {
            metricsManager =
                    new DefaultMetricsManager<>(
                            (int) interval.toMinutes(), TimeUnit.MINUTES, metricsCallback);
            metricsManager.start();
        }
    }

    private void doShutdown() {
        if (metricsManager != null) {
            metricsManager.stop();
            metricsManager.clear();
            metricsManager = null;
        }
    }

    @Override
    public void addMonitors(
            CacheManager<K, V> cacheManager, Cache<K, V> cache, QuickJavaConfig javaConfig) {
        if (metricsManager == null) {
            return;
        }
        cache = CacheUtil.getAbstractCache(cache);
        // 处理多级缓存
        if (cache instanceof MultiLevelCache) {
            addMultiLevelCacheMonitors((MultiLevelCache<K, V>) cache, javaConfig);
        }

        // 添加主缓存监控
        addMainCacheMonitor(cache, javaConfig);
    }

    private void addMultiLevelCacheMonitors(
            MultiLevelCache<K, V> multiLevelCache, QuickJavaConfig quickConfig) {
        if (multiLevelCache.getCaches().length == 2) {
            Cache<K, V> local = multiLevelCache.getCaches()[0];
            Cache<K, V> remote = multiLevelCache.getCaches()[1];

            DefaultCacheMonitor<K, V> localMonitor =
                    new DefaultCacheMonitor<>(
                            quickConfig.getGroupName(), quickConfig.getName() + "_local");
            local.config().getMonitors().add(localMonitor);

            DefaultCacheMonitor<K, V> remoteMonitor =
                    new DefaultCacheMonitor<>(
                            quickConfig.getGroupName(), quickConfig.getName() + "_remote");
            remote.config().getMonitors().add(remoteMonitor);

            metricsManager.add(localMonitor, remoteMonitor);
        }
    }

    private void addMainCacheMonitor(Cache<K, V> cache, QuickJavaConfig quickConfig) {
        DefaultCacheMonitor<K, V> monitor =
                new DefaultCacheMonitor<>(quickConfig.getGroupName(), quickConfig.getName());
        cache.config().getMonitors().add(monitor);
        metricsManager.add(monitor);
    }
}
