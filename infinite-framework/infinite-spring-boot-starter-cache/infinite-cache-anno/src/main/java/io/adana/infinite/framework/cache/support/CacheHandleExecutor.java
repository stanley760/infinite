package io.adana.infinite.framework.cache.support;

import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.core.manager.CacheContextManager;
import io.adana.infinite.framework.cache.strategy.CacheHandleStrategy;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author stanley
 * @description:
 * @date 2025-06-18 17:51
 * @version 1.0
 */
public class CacheHandleExecutor<K, V> {

    private final List<CacheHandleStrategy<K, V>> strategies;

    public CacheHandleExecutor(List<CacheHandleStrategy<K, V>> strategies) {
        this.strategies =
                strategies.stream()
                        .sorted(Comparator.comparingInt(CacheHandleStrategy::getPriority))
                        .collect(Collectors.toList());
    }

    public Object execute(CacheInvokeContext<K, V> context) throws Throwable {
        CacheInvokeConfig<K, V> config = context.getCacheInvokeConfig();

        if (config.isEnableCacheContext()) {
            return CacheContextManager.enableCache(
                    () -> {
                        try {
                            return doExecute(context);
                        } catch (Throwable e) {
                            throw new RuntimeException(e);
                        }
                    });
        } else {
            return doExecute(context);
        }
    }

    private Object doExecute(CacheInvokeContext<K, V> context) throws Throwable {
        CacheInvokeConfig<K, V> config = context.getCacheInvokeConfig();

        for (CacheHandleStrategy<K, V> strategy : strategies) {
            if (strategy.supports(config)) {
                return strategy.execute(context);
            }
        }

        // 默认执行原方法
        return context.getInvoker().invoke();
    }
}
