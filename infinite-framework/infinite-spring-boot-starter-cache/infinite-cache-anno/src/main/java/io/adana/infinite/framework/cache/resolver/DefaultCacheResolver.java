package io.adana.infinite.framework.cache.resolver;

import io.adana.infinite.framework.cache.config.*;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import io.adana.infinite.framework.cache.support.ConfigProvider;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @description:
 * @date 2025-06-17 15:42
 * @version 1.0
 */
@Slf4j
public class DefaultCacheResolver<K, V> implements CacheResolver<K, V> {

    private final CacheManager<K, V> cacheManager;

    private final ConfigProvider<K, V> configProvider;

    public DefaultCacheResolver(
            CacheManager<K, V> cacheManager, ConfigProvider<K, V> configProvider) {
        this.cacheManager = cacheManager;
        this.configProvider = configProvider;
    }

    @Override
    public Cache<K, V> resolveCache(
            CacheInvokeContext<K, V> invokeContext, CacheAnnotationConfig<K, V> annoConfig) {
        Cache<K, V> cache = annoConfig.getCache();
        if (cache != null) {
            return cache;
        }

        if (annoConfig instanceof CacheExtendAnnotationConfig) {
            cache =
                    createCacheByConfig(
                            (CacheExtendAnnotationConfig<K, V>) annoConfig, invokeContext);
        } else if ((annoConfig instanceof CacheInvalidateAnnotationConfig)
                || (annoConfig instanceof CacheUpdateAnnotationConfig)) {
            cache = cacheManager.getCache(annoConfig.getGroup(), annoConfig.getName());
            if (cache == null) {
                ConfigMap<K, V> configMap = invokeContext.getConfigMap();
                CacheExtendAnnotationConfig<K, V> cac =
                        configMap.getByCacheName(annoConfig.getGroup(), annoConfig.getName());
                if (cac == null) {
                    String message =
                            "can't find cache definition with area="
                                    + annoConfig.getGroup()
                                    + " name="
                                    + annoConfig.getName()
                                    + ", specified in "
                                    + annoConfig.getDefineMethod();
                    CacheConfigException e = new CacheConfigException(message);
                    log.error("Cache operation aborted because can't find cached definition", e);
                    return null;
                }
                cache = createCacheByConfig(cac, invokeContext);
            }
        }
        annoConfig.setCache(cache);
        return cache;
    }

    private Cache<K, V> createCacheByConfig(
            CacheExtendAnnotationConfig<K, V> ac, CacheInvokeContext<K, V> invokeContext) {
        String group = ac.getGroup();
        String cacheName = ac.getName();
        if (CacheConstant.isUndefined(cacheName)) {
            cacheName =
                    configProvider
                            .createCacheNameGenerator(invokeContext.getHiddenPackages())
                            .generateCacheName(
                                    invokeContext.getMethod(), invokeContext.getTargetObject());
        }
        return createOrGetCache(ac, group, cacheName);
    }

    private Cache<K, V> createOrGetCache(
            CacheExtendAnnotationConfig<K, V> cac, String area, String cacheName) {
        QuickJavaConfig.Builder b = QuickJavaConfig.newBuilder(area, cacheName);
        TimeUnit timeUnit = cac.getTimeUnit();
        if (cac.getExpire() > 0) {
            b.expire(Duration.ofMillis(timeUnit.toMillis(cac.getExpire())));
        }
        if (cac.getLocalExpire() > 0) {
            b.localExpire(Duration.ofMillis(timeUnit.toMillis(cac.getLocalExpire())));
        }
        if (cac.getLocalLimit() > 0) {
            b.localLimit(cac.getLocalLimit());
        }
        b.cacheType(cac.getCacheType());
        b.syncLocal(cac.isSyncLocal());
        if (!CacheConstant.isUndefined(cac.getKeyConvertor())) {
            b.keyConvertor(configProvider.parseKeyConvertor(cac.getKeyConvertor()));
        }
        if (!CacheConstant.isUndefined(cac.getSerialPolicy())) {
            b.valueEncoder(configProvider.parseValueEncoder(cac.getSerialPolicy()));
            b.valueDecoder(configProvider.parseValueDecoder(cac.getSerialPolicy()));
        }
        b.cacheNullValue(cac.isCacheNullValue());
        PenetrationProtectConfig ppc = cac.getPenetrationProtectConfig();
        if (ppc != null) {
            b.penetrationProtect(ppc.isPenetrationProtect());
            b.penetrationProtectTimeout(ppc.getPenetrationProtectTimeout());
        }
        b.refreshPolicy(cac.getRefreshPolicy());
        return cacheManager.getOrCreateCache(b.build());
    }
}
