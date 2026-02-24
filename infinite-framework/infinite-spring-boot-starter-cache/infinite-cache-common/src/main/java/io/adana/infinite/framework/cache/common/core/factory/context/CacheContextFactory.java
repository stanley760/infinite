package io.adana.infinite.framework.cache.common.core.factory.context;

import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;

/**
 * @author ywb
 * @description: Context工厂接口 --- 使用工厂模式解耦Context创建
 * @datetime 2025-06-19 9:47
 * @version: 1.0
 */
public interface CacheContextFactory<K, V> {

    CacheInvokeContext<K, V> newInvokeContext();
}
