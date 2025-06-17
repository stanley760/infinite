package io.adana.infinite.framework.cache.common.core.support.context;

import io.adana.infinite.framework.cache.common.core.annotation.Invoker;
import io.adana.infinite.framework.cache.common.core.support.config.CacheInvokeConfig;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Method;

/**
 * @author stanley
 * @description: 缓存调用上下文 - 纯数据载体
 * @datetime 2025-06-17 15:12
 * @version: 1.0
 */
@Getter
@Setter
public class CacheInvokeContext<K, V> {

    private Invoker invoker;

    private Method method;

    private Object[] args;

    private CacheInvokeConfig<K, V> cacheInvokeConfig;

    private Object targetObject;

    private Object result;

    private String[] hiddenPackages;
}
