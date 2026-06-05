package io.adana.infinite.framework.cache.core.support;

import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.decorator.AbstractCacheDecorator;
import io.adana.infinite.framework.cache.core.event.CacheEvent;
import io.adana.infinite.framework.cache.core.exception.CacheInvokeException;
import io.adana.infinite.framework.cache.core.strategy.CacheLoadingStrategy;
import io.adana.infinite.framework.cache.core.strategy.SimpleCacheLoadingStrategy;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import lombok.Setter;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * @author stanley
 * @description:
 * @date 2025-05-21 16:58
 * @version 1.0
 */
public class LoadingCache<K, V> extends AbstractCacheDecorator<K, V> {

    protected Consumer<CacheEvent<K, V>> eventConsumer;

    protected CacheConfig<K, V> config;
    @Setter
    protected CacheLoadingStrategy<K, V> loadingStrategy;

    public LoadingCache(Cache<K, V> cache) {
        super(cache);
        this.config = config();
        this.eventConsumer = CacheUtil.getAbstractCache(cache)::notify;
        this.loadingStrategy = new SimpleCacheLoadingStrategy<>(eventConsumer);
    }

    @Override
    public V get(K key) throws CacheInvokeException {
        return loadingStrategy.loadValue(key, config.getLoader(), this);
    }

    @Override
    public Map<K, V> getAll(Set<? extends K> keys) throws CacheInvokeException {
        return loadingStrategy.loadValues(keys, config.getLoader(), this);
    }

}
