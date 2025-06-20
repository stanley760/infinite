package io.adana.infinite.framework.cache.common.config.aspecj;

import io.adana.infinite.framework.cache.common.config.aop.CachePointcut;
import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.provider.ConfigProvider;
import io.adana.infinite.framework.cache.common.core.annotation.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.common.core.annotation.config.ConfigMap;
import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.common.core.handle.CacheHandleExecutor;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-20 9:55
 * @version: 1.0
 */
@Aspect
@Component
public class CacheAspect<K, V> {
    private final ApplicationContext applicationContext;
    private final ConfigMap<K, V> configMap;
    private final GlobalCacheConfig<?> globalCacheConfig;
    private final CacheHandleExecutor<K, V> cacheHandleExecutor;
    private final ConfigProvider<K, V> configProvider;
    private final CacheManager<K, V> cacheManager;

    @Autowired
    public CacheAspect(ApplicationContext applicationContext, ConfigMap<K, V> configMap, GlobalCacheConfig<?> globalCacheConfig, CacheHandleExecutor<K, V> cacheHandleExecutor) {
        this.applicationContext = applicationContext;
        this.configMap = configMap;
        this.globalCacheConfig = globalCacheConfig;
        this.cacheHandleExecutor = cacheHandleExecutor;
        this.configProvider = applicationContext.getBean(ConfigProvider.class);
        this.cacheManager = applicationContext.getBean(CacheManager.class);
    }

    @Pointcut("@annotation(io.adana.infinite.framework.cache.common.config.annotation.Cached) || " +
            "@annotation(io.adana.infinite.framework.cache.common.config.annotation.CacheUpdate) || " +
            "@annotation(io.adana.infinite.framework.cache.common.config.annotation.CacheInvalidate)")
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

        CacheInvokeConfig<K, V> cac = null;
        if (target != null) {
            String key = CachePointcut.getKey(method, target.getClass());
            cac = configMap.getByMethodInfo(key);
        }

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
