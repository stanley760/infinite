package io.adana.infinite.framework.cache.config;

import io.adana.infinite.framework.cache.aop.CachePointcut;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.support.CacheHandleExecutor;
import io.adana.infinite.framework.cache.support.ConfigProvider;
import io.adana.infinite.framework.cache.support.GlobalCacheConfig;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import io.adana.infinite.framework.cache.annotation.Cached;
import io.adana.infinite.framework.cache.annotation.CacheUpdate;
import io.adana.infinite.framework.cache.annotation.CacheInvalidate;
import java.lang.reflect.Method;

/**
 * @author stanley
 * @description:
 * @date 2025-06-20 9:55
 * @version 1.0
 */
@Aspect
@Component
@SuppressWarnings({"unchecked"})
public class CacheAspect<K, V> {
    private final ConfigMap<K, V> configMap;
    private final GlobalCacheConfig<?> globalCacheConfig;
    private final CacheHandleExecutor<K, V> cacheHandleExecutor;
    private final ConfigProvider<K, V> configProvider;
    private final CacheManager<K, V> cacheManager;

    @Autowired
    public CacheAspect(ApplicationContext applicationContext, ConfigMap<K, V> configMap, GlobalCacheConfig<?> globalCacheConfig, CacheHandleExecutor<K, V> cacheHandleExecutor) {
        this.configMap = configMap;
        this.globalCacheConfig = globalCacheConfig;
        this.cacheHandleExecutor = cacheHandleExecutor;
        this.configProvider = applicationContext.getBean(ConfigProvider.class);
        this.cacheManager = applicationContext.getBean(CacheManager.class);
    }

    @Pointcut("@annotation(Cached) || " +
            "@annotation(CacheUpdate) || " +
            "@annotation(CacheInvalidate)")
    public void cachePointcut() {
    }

    @Around("cachePointcut()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
       if (globalCacheConfig == null || !globalCacheConfig.isEnableMethodCache()) {
            return pjp.proceed();
        }
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        Method method = signature.getMethod();
        Object target = pjp.getTarget();

        return executeCacheHandle(pjp, target, method);
    }

    public Object executeCacheHandle(ProceedingJoinPoint pjp, Object target, Method method) throws Throwable {
        CacheInvokeConfig<K, V> cac = (target != null) ?
                configMap.getByMethodInfo(CachePointcut.getKey(method, target.getClass())) : null;

        if (cac == null || cac == CacheInvokeConfig.getNoCacheInvokeConfigInstance()) {
            return pjp.proceed();
        }

        CacheInvokeContext<K, V> context = configProvider.newContext(cacheManager).createCacheInvokeContext(configMap);
        context.setTargetObject(target);
        context.setInvoker(pjp::proceed);
        context.setMethod(method);
        context.setArgs(pjp.getArgs());
        context.setCacheInvokeConfig(cac);
        context.setHiddenPackages(globalCacheConfig.getHiddenPackages());
        return cacheHandleExecutor.execute(context);
    }
}
