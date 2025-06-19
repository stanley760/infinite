package io.adana.infinite.framework.cache.common.core.strategy.handle;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheResp;
import io.adana.infinite.framework.cache.common.core.event.CacheEvent;
import io.adana.infinite.framework.cache.common.core.exception.CacheInvokeException;
import io.adana.infinite.framework.cache.common.core.function.CacheLoader;
import io.adana.infinite.framework.cache.common.core.manager.CacheContextManager;
import io.adana.infinite.framework.cache.common.core.resolver.CacheResolver;
import io.adana.infinite.framework.cache.common.core.support.AbstractCache;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.support.ProxyCache;
import io.adana.infinite.framework.cache.common.core.util.ExpressionUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-19 14:09
 * @version: 1.0
 */
@Slf4j
public class CacheInvokeHandleStrategy<K, V> implements CacheHandleStrategy<K, V> {

    private final CacheResolver<K, V> cacheResolver;

    public CacheInvokeHandleStrategy(CacheResolver<K, V> cacheResolver) {
        this.cacheResolver = cacheResolver;
    }

    @Override
    public Object execute(CacheInvokeContext<K, V> context) throws Throwable {
        CacheExtendAnnotationConfig<K, V> config = context.getCacheInvokeConfig().getCacheExtendAnnotationConfig();
        try (Cache<K, V> cache = cacheResolver.resolveCache(context, config)) {

            if (cache == null) {
                log.error("no cache with name: {}", context.getMethod());
                return invokeOriginal(context);
            }

            Object key = ExpressionUtil.evaluateKey(context, config);
            if (key == null || !ExpressionUtil.evaluateCondition(context, config)) {
                return loadAndCount(context, cache, (K) key);
            }

            try {
                CacheLoader<K, V> loader = new CacheLoader<>() {
                    @Override
                    public V load(Object k) throws Throwable {
                        Object result = invokeOriginal(context);
                        context.setResult(result);
                        return (V) result;
                    }

                    @Override
                    public boolean banCacheUpdate() {
                        return !ExpressionUtil.evaluatePostCondition(context, config);
                    }
                };
                return cache.computeIfAbsent((K) key, loader);
            } catch (CacheInvokeException e) {
                throw e.getCause();
            }
        }
    }

    private Object loadAndCount(CacheInvokeContext<K, V> context, Cache<K, V> cache, K key) throws Throwable {
        long startTime = System.currentTimeMillis();
        Object value = null;
        boolean success = false;
        try {
            value = invokeOriginal(context);
            success = true;
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            CacheResp resp = success ? CacheResp.SUCCESS_WITHOUT_MSG : CacheResp.FAIL_WITHOUT_MSG;
            CacheEvent<K, V> event = CacheEvent.createPutEvent(cache, duration, key, (V) value, resp);
            // 发布事件逻辑
            while (cache instanceof ProxyCache) {
                cache = ((ProxyCache) cache).getTargetCache();
            }
            if (cache instanceof AbstractCache) {
                ((AbstractCache) cache).notify(event);
            }
        }
        return value;
    }

    private Object invokeOriginal(CacheInvokeContext<K, V> context) throws Throwable {
        return context.getInvoker().invoke();
    }

    @Override
    public boolean supports(CacheInvokeConfig<K, V> config) {
        CacheExtendAnnotationConfig<K, V> cachedConfig = config.getCacheExtendAnnotationConfig();
        return cachedConfig != null && (cachedConfig.isEnabled() || CacheContextManager.isEnabled());
    }

    @Override
    public int getPriority() {
        return CacheHandlerPriority.Invoke.ordinal();
    }
}
