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

import java.lang.reflect.Method;

/**
 * AOP aspect that intercepts methods annotated with cache annotations ({@code @Cached},
 * {@code @CacheUpdate}, {@code @CacheInvalidate}) and delegates execution to the
 * {@link CacheHandleExecutor}.
 *
 * <p>On each intercepted invocation the aspect looks up the pre-computed
 * {@link CacheInvokeConfig} from the shared {@link ConfigMap}, builds a
 * {@link CacheInvokeContext} carrying the target object, method, arguments, and
 * the proceed lambda, then hands off to {@link CacheHandleExecutor#execute} which
 * handles cache read/write/invalidate logic according to the resolved config.
 *
 * <p>If method-level caching is disabled globally ({@link GlobalCacheConfig#isEnableMethodCache()})
 * or no cache config is found for the method, the join point proceeds without any
 * cache interaction.
 *
 * @author stanley
 * @since 1.0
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
    public CacheAspect(
            ApplicationContext applicationContext,
            ConfigMap<K, V> configMap,
            GlobalCacheConfig<?> globalCacheConfig,
            CacheHandleExecutor<K, V> cacheHandleExecutor) {
        this.configMap = configMap;
        this.globalCacheConfig = globalCacheConfig;
        this.cacheHandleExecutor = cacheHandleExecutor;
        this.configProvider = applicationContext.getBean(ConfigProvider.class);
        this.cacheManager = applicationContext.getBean(CacheManager.class);
    }

    @Pointcut(
            "@annotation(Cached) || "
                    + "@annotation(CacheUpdate) || "
                    + "@annotation(CacheInvalidate)")
    public void cachePointcut() {}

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

    public Object executeCacheHandle(ProceedingJoinPoint pjp, Object target, Method method)
            throws Throwable {
        CacheInvokeConfig<K, V> cac =
                (target != null)
                        ? configMap.getByMethodInfo(CachePointcut.getKey(method, target.getClass()))
                        : null;

        if (cac == null || cac == CacheInvokeConfig.getNoCacheInvokeConfigInstance()) {
            return pjp.proceed();
        }

        CacheInvokeContext<K, V> context =
                configProvider.newContext(cacheManager).createCacheInvokeContext(configMap);
        context.setTargetObject(target);
        context.setInvoker(pjp::proceed);
        context.setMethod(method);
        context.setArgs(pjp.getArgs());
        context.setCacheInvokeConfig(cac);
        context.setHiddenPackages(globalCacheConfig.getHiddenPackages());
        return cacheHandleExecutor.execute(context);
    }
}
