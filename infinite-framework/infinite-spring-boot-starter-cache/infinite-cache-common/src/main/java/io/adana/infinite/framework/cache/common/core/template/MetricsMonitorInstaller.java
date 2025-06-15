package io.adana.infinite.framework.cache.common.core.template;

import io.adana.infinite.framework.cache.common.core.cache.Cache;
import io.adana.infinite.framework.cache.common.core.cache.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.metric.StatInfo;
import io.adana.infinite.framework.cache.common.core.util.CacheUtil;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * @author stanley
 * @description: TODO
 * @datetime 2025-06-13 10:58
 * @version: 1.0
 */
public class MetricsMonitorInstaller implements CacheMonitorInstaller {
    private final Consumer<StatInfo> metricsCallback;
    private final Duration interval;

    private DefaultMetricsManager metricsManager;

    private boolean initialized = false;
    private boolean shutdown = false;

    public MetricsMonitorInstaller(Consumer<StatInfo> metricsCallback, Duration interval) {
        this.metricsCallback = metricsCallback;
        this.interval = interval;
    }

    public synchronized void init() {
        if (initialized) return;
        if (metricsCallback != null && interval != null) {
            metricsManager = new DefaultMetricsManager((int) interval.toMinutes(),
                    TimeUnit.MINUTES, metricsCallback);
            metricsManager.start();
        }
        initialized = true;
        shutdown = false;
    }

    public synchronized void shutdown() {
        if (!initialized || shutdown) return;
        if (metricsManager != null) {
            metricsManager.stop();
            metricsManager.clear();
            metricsManager = null;
        }
        shutdown = true;
        initialized = false;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isShutdown() {
        return shutdown;
    }

    @Override
    public void addMonitors(CacheManager cacheManager, Cache cache, QuickJavaConfig quickConfig) {
        if (metricsManager == null) {
            return;
        }
        cache = CacheUtil.getAbstractCache(cache);
        if (cache instanceof MultiLevelCache) {
            MultiLevelCache mc = (MultiLevelCache) cache;
            if (mc.caches().length == 2) {
                Cache local = mc.caches()[0];
                Cache remote = mc.caches()[1];
                DefaultCacheMonitor localMonitor = new DefaultCacheMonitor(quickConfig.getName() + "_local");
                local.config().getMonitors().add(localMonitor);
                DefaultCacheMonitor remoteMonitor = new DefaultCacheMonitor(quickConfig.getName() + "_remote");
                remote.config().getMonitors().add(remoteMonitor);
                metricsManager.add(localMonitor, remoteMonitor);
            }
        }

        DefaultCacheMonitor monitor = new DefaultCacheMonitor(quickConfig.getName());
        cache.config().getMonitors().add(monitor);
        metricsManager.add(monitor);
    }
}
