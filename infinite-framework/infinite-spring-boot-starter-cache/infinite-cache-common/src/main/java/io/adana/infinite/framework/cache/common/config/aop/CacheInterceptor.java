package io.adana.infinite.framework.cache.common.config.aop;

import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.provider.ConfigProvider;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.common.core.annotation.config.ConfigMap;
import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.common.core.handle.CacheHandleExecutor;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.resolver.CacheResolver;
import io.adana.infinite.framework.cache.common.core.resolver.DefaultCacheResolver;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheHandleStrategy;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheInvalidateHandleStrategy;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheInvokeHandleStrategy;
import io.adana.infinite.framework.cache.common.core.strategy.handle.CacheUpdateHandleStrategy;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

import java.lang.reflect.Method;
import java.util.List;

/**
 * @author stanley
 * @description: cache Interceptor.
 * @datetime 2025-06-19 16:30
 * @version: 1.0
 */
@Slf4j
public class CacheInterceptor<K, V> implements MethodInterceptor, ApplicationContextAware {


    @Setter
    private ConfigMap<K, V> configMap;

    private ApplicationContext applicationContext;

    private GlobalCacheConfig<?> globalCacheConfig;

    private ConfigProvider<K, V> configProvider;

    private CacheManager<K, V> cacheManager;

    private CacheHandleExecutor<K, V> cacheHandleExecutor;

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        if (configProvider == null) {
            configProvider = applicationContext.getBean(ConfigProvider.class);
        }
        if (configMap == null) {
            configMap = applicationContext.getBean(ConfigMap.class);
        }
        if (configProvider != null && globalCacheConfig == null) {
            globalCacheConfig = configProvider.getGlobalCacheConfig();
        }
        if (globalCacheConfig == null || !globalCacheConfig.isEnableMethodCache()) {
            return invocation.proceed();
        }
        if (cacheManager == null) {
            cacheManager = applicationContext.getBean(CacheManager.class);
            if (cacheManager == null) {
                log.error("There is no cache manager instance in spring context");
                return invocation.proceed();
            }
        }
        if (cacheHandleExecutor == null) {
            CacheResolver<K, V> cacheResolver = new DefaultCacheResolver<>(cacheManager, configProvider);

            List<CacheHandleStrategy<K, V>> strategies = List.of(
                    new CacheInvalidateHandleStrategy<>(cacheResolver),
                    new CacheUpdateHandleStrategy<>(cacheResolver),
                    new CacheInvokeHandleStrategy<>(cacheResolver)
                    );

            // 初始化缓存操作执行器
            cacheHandleExecutor = new CacheHandleExecutor<>(strategies);
        }
        Method method = invocation.getMethod();
        Object obj = invocation.getThis();
        CacheInvokeConfig<K, V> cac = null;
        if (obj != null) {
            String key = CachePointcut.getKey(method, obj.getClass());
            cac  = configMap.getByMethodInfo(key);
        }

        if (cac == null || cac == CacheInvokeConfig.getNoCacheInvokeConfigInstance()) {
            return invocation.proceed();
        }

        CacheInvokeContext<K, V> context = configProvider.newContext(cacheManager).createCacheInvokeContext(configMap);
        context.setTargetObject(invocation.getThis());
        context.setInvoker(invocation::proceed);
        context.setMethod(method);
        context.setArgs(invocation.getArguments());
        context.setCacheInvokeConfig(cac);
        context.setHiddenPackages(globalCacheConfig.getHiddenPackages());
        return cacheHandleExecutor.execute(context);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

}
