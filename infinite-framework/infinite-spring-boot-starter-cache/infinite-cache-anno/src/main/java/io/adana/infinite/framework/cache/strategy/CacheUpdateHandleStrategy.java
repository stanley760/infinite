package io.adana.infinite.framework.cache.strategy;

import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.config.CacheUpdateAnnotationConfig;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.resolver.CacheResolver;
import io.adana.infinite.framework.cache.util.ExpressionUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @date 2025-06-19 16:05
 * @version 1.0
 */
@Slf4j
@SuppressWarnings("unchecked")
public class CacheUpdateHandleStrategy<K, V> implements CacheHandleStrategy<K, V> {

    private final CacheResolver<K, V> cacheResolver;

    public CacheUpdateHandleStrategy(CacheResolver<K, V> cacheResolver) {
        this.cacheResolver = cacheResolver;
    }

    @Override
    public Object execute(CacheInvokeContext<K, V> context) throws Throwable {
        Object result = context.getInvoker().invoke();
        context.setResult(result);

        CacheUpdateAnnotationConfig<K, V> config =
                context.getCacheInvokeConfig().getUpdateAnnoConfig();
        updateCache(context, config);

        return result;
    }

    private void updateCache(
            CacheInvokeContext<K, V> context, CacheUpdateAnnotationConfig<K, V> config) {
        Cache<K, V> cache = cacheResolver.resolveCache(context, config);
        if (cache == null) {
            return;
        }

        if (ExpressionUtil.evaluateCondition(context, config)) {
            return;
        }

        Object key = ExpressionUtil.evaluateKey(context, config);
        Object value = ExpressionUtil.evaluateValue(context, config);

        if (key == null || value == ExpressionUtil.EVAL_FAILED) {
            return;
        }

        if (config.isMulti()) {
            updateMultipleEntries(cache, key, value, config);
        } else {
            cache.put((K) key, (V) value);
        }
    }

    private void updateMultipleEntries(
            Cache<K, V> cache, Object key, Object value, CacheUpdateAnnotationConfig<K, V> config) {
        if (value == null) {
            return;
        }

        Iterable<?> keyIterable = toIterable(key);
        Iterable<?> valueIterable = toIterable(value);

        if (keyIterable == null) {
            log.error(
                    "cache @CacheUpdate key is not instance of Iterable or array: {}",
                    config.getDefineMethod());
            return;
        }

        if (valueIterable == null) {
            log.error(
                    "cache @CacheUpdate value is not instance of Iterable or array: {}",
                    config.getDefineMethod());
            return;
        }

        List<K> keyList = new ArrayList<>();
        List<V> valueList = new ArrayList<>();

        keyIterable.forEach(e -> keyList.add((K) e));
        valueIterable.forEach(e -> valueList.add((V) e));

        if (keyList.size() != valueList.size()) {
            log.error(
                    "cache @CacheUpdate key size not equals with value size: {}",
                    config.getDefineMethod());
            return;
        }

        Map<K, V> updateMap = new HashMap<>();
        for (int i = 0; i < keyList.size(); i++) {
            updateMap.put(keyList.get(i), valueList.get(i));
        }
        cache.putAll(updateMap);
    }

    @Override
    public boolean supports(CacheInvokeConfig<K, V> config) {
        return config.getUpdateAnnoConfig() != null;
    }

    @Override
    public int getPriority() {
        return CacheHandlerPriority.Update.ordinal();
    }
}
