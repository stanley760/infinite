package io.adana.infinite.framework.cache.aop;

import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.config.ConfigMap;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.resolver.CacheResolver;
import io.adana.infinite.framework.cache.resolver.DefaultCacheResolver;
import io.adana.infinite.framework.cache.strategy.CacheHandleStrategy;
import io.adana.infinite.framework.cache.strategy.CacheInvalidateHandleStrategy;
import io.adana.infinite.framework.cache.strategy.CacheInvokeHandleStrategy;
import io.adana.infinite.framework.cache.strategy.CacheUpdateHandleStrategy;
import io.adana.infinite.framework.cache.support.CacheHandleExecutor;
import io.adana.infinite.framework.cache.support.ConfigProvider;
import io.adana.infinite.framework.cache.support.GlobalCacheConfig;
import java.lang.reflect.Method;
import java.util.List;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

/**
 * cache Interceptor.
 *
 * @author stanley
 * @date 2025-06-19 16:30
 * @version 1.0
 */
@Slf4j
@SuppressWarnings("unchecked")
public class CacheInterceptor<K, V> implements MethodInterceptor, ApplicationContextAware {

    @Setter private ConfigMap<K, V> configMap;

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
            CacheResolver<K, V> cacheResolver =
                    new DefaultCacheResolver<>(cacheManager, configProvider);

            // P3 开孔：Spring 容器中的自定义策略（如治理策略）与内置策略合并，按 priority 排序
            List<CacheHandleStrategy<K, V>> strategies = new java.util.ArrayList<>();
            applicationContext.getBeanProvider(CacheHandleStrategy.class).stream()
                    .forEach(s -> strategies.add((CacheHandleStrategy<K, V>) s));
            strategies.add(new CacheInvalidateHandleStrategy<>(cacheResolver));
            strategies.add(new CacheUpdateHandleStrategy<>(cacheResolver));
            strategies.add(new CacheInvokeHandleStrategy<>(cacheResolver));

            // 初始化缓存操作执行器
            cacheHandleExecutor = new CacheHandleExecutor<>(strategies);
        }
        Method method = invocation.getMethod();
        Object obj = invocation.getThis();
        CacheInvokeConfig<K, V> cac = null;
        if (obj != null) {
            String key = CachePointcut.getKey(method, obj.getClass());
            cac = configMap.getByMethodInfo(key);
        }

        if (cac == null || cac == CacheInvokeConfig.getNoCacheInvokeConfigInstance()) {
            return invocation.proceed();
        }

        CacheInvokeContext<K, V> context =
                configProvider.newContext(cacheManager).createCacheInvokeContext(configMap);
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
