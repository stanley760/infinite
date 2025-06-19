package io.adana.infinite.framework.cache.common.core.strategy.handle;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheInvalidateAnnotationConfig;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.common.core.resolver.CacheResolver;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.util.ExpressionUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.Set;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-19 14:38
 * @version: 1.0
 */
@Slf4j
public class CacheInvalidateHandleStrategy<K, V> implements CacheHandleStrategy<K, V> {

    private final CacheResolver<K, V> cacheResolver;

    public CacheInvalidateHandleStrategy(CacheResolver<K, V> cacheResolver) {
        this.cacheResolver = cacheResolver;
    }

    @Override
    public Object execute(CacheInvokeContext<K, V> context) throws Throwable {
        Object result = context.getInvoker().invoke();
        context.setResult(result);

        for (CacheInvalidateAnnotationConfig<K, V> config : context.getCacheInvokeConfig().getInvalidateAnnoConfigs()) {
            invalidateCache(context, config);
        }

        return result;
    }

    private void invalidateCache(CacheInvokeContext<K, V> context, CacheInvalidateAnnotationConfig<K, V> config) {
        try (Cache<K, V> cache = cacheResolver.resolveCache(context, config)) {
            if (cache == null || !ExpressionUtil.evaluateCondition(context, config)) {
                return;
            }

            Object key = ExpressionUtil.evaluateKey(context, config);
            if (key == null) {
                return;
            }

            if (config.isMulti()) {
                Iterable<?> it = toIterable(key);
                if (it == null) {
                    log.error("cache @CacheInvalidate key is not instance of Iterable or array: {}", config.getDefineMethod());
                    return;
                }
                Set<Object> keys = new HashSet<>();
                it.forEach(keys::add);
                cache.evictAll((Set<? extends K>) keys);
            } else {
                cache.evict((K) key);
            }
        }
    }

    @Override
    public boolean supports(CacheInvokeConfig<K, V> config) {
        return config.getInvalidateAnnoConfigs() != null && !config.getInvalidateAnnoConfigs().isEmpty();
    }

    @Override
    public int getPriority() {
        return CacheHandlerPriority.Invalidate.ordinal();
    }
}
