package io.adana.infinite.framework.cache.common.core.template;

import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.common.core.function.CacheMonitor;
import io.adana.infinite.framework.cache.common.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.monitor.CacheNotifyMonitor;
import io.adana.infinite.framework.cache.common.core.util.CacheUtil;

import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-13 10:27
 * @version: 1.0
 */
public class NotifyMonitorInstaller<K, V> implements CacheMonitorInstaller<K, V> {

    private final Function<String, CacheBuilder<?>> remoteBuilderTemplate;

    public NotifyMonitorInstaller(Function<String, CacheBuilder<?>> remoteBuilderTemplate) {
        this.remoteBuilderTemplate = remoteBuilderTemplate;
    }

    @Override
    public void addMonitors(CacheManager<K, V> cacheManager, Cache<K, V> cache, QuickJavaConfig quickConfig) {
        if (quickConfig.getSyncLocal() == null || !quickConfig.getSyncLocal()) {
            return;
        }
        if (!(CacheUtil.getAbstractCache(cache) instanceof MultiLevelCache)) {
            return;
        }
        String group = quickConfig.getGroupName();
        final ExternalCacheBuilder<?> cacheBuilder = (ExternalCacheBuilder<?>) remoteBuilderTemplate.apply(group);
        if (cacheBuilder == null || !cacheBuilder.supportBroadcast()
                || cacheBuilder.getConfig().getBroadcastChannel() == null) {
            return;
        }

        if (cacheManager.getBroadcastManager(group) == null) {
            BroadcastManager<K, V> cm = cacheBuilder.createBroadcastManager(cacheManager);
            if (cm != null) {
                cm.startSubscribe();
                cacheManager.putBroadcastManager(group, cm);
            }
        }

        CacheMonitor<K, V> monitor = new CacheNotifyMonitor<>(cacheManager, group, quickConfig.getName());
        cache.config().getMonitors().add(monitor);
    }
}
