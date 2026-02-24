package io.adana.infinite.framework.cache.common.core.handle;

import io.adana.infinite.framework.cache.common.core.annotation.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.common.core.annotation.config.ConfigMap;
import io.adana.infinite.framework.cache.common.core.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.common.core.util.ClassUtil;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.function.Supplier;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-18 17:53
 * @version: 1.0
 */
@Slf4j
public class CacheHandler<K, V> implements InvocationHandler {

    private final Object target;
    private final ConfigMap<K, V> configMap;
    private final Supplier<CacheInvokeContext<K, V>> contextSupplier;
    private final String[] hiddenPackages;
    private final CacheHandleExecutor<K, V> executor;

    public CacheHandler(Object target, ConfigMap<K, V> configMap, Supplier<CacheInvokeContext<K, V>> contextSupplier,
                        String[] hiddenPackages, CacheHandleExecutor<K, V> executor) {
        this.target = target;
        this.configMap = configMap;
        this.contextSupplier = contextSupplier;
        this.hiddenPackages = hiddenPackages;
        this.executor = executor;
    }


    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String methodSignature = ClassUtil.getMethodSig(method);
        CacheInvokeConfig<K, V> config = configMap.getByMethodInfo(methodSignature);

        if (config == null) {
            return method.invoke(target, args);
        }

        CacheInvokeContext<K, V> context = createContext(method, args, config);
        return executor.execute(context);
    }

    private CacheInvokeContext<K, V> createContext(Method method, Object[] args, CacheInvokeConfig<K, V> config) {
        CacheInvokeContext<K, V> context = contextSupplier.get();
        context.setMethod(method);
        context.setArgs(args);
        context.setCacheInvokeConfig(config);
        context.setHiddenPackages(hiddenPackages);
        context.setInvoker(() -> method.invoke(target, args));
        return context;
    }


}
