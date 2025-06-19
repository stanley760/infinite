package io.adana.infinite.framework.cache.common.core.strategy.handle;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-19 11:13
 * @version: 1.0
 */
public interface CacheHandleStrategy<K, V> {

    /**
     * 执行缓存操作
     * @param context 缓存调用上下文
     * @return 执行结果
     * @throws Throwable 执行异常
     */
    Object execute(CacheInvokeContext<K, V> context) throws Throwable;

    /**
     * 判断是否支持该配置
     * @param config 缓存调用配置
     * @return 是否支持
     */
    boolean supports(CacheInvokeConfig<K, V> config);

    default int getPriority() {
        return 100;
    }

    default Iterable<?> toIterable(Object obj) {
        if (obj.getClass().isArray()) {
            if (obj instanceof Object[]) {
                return Arrays.asList((Object[]) obj);
            } else {
                List<Object> list = new ArrayList<>();
                int len = Array.getLength(obj);
                for (int i = 0; i < len; i++) {
                    list.add(Array.get(obj, i));
                }
                return list;
            }
        } else if (obj instanceof Iterable) {
            return (Iterable<?>) obj;
        } else {
            return null;
        }
    }
}
