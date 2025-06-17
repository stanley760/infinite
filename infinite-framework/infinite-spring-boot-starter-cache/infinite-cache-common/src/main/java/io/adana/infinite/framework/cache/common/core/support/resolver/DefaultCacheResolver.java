package io.adana.infinite.framework.cache.common.core.support.resolver;

import io.adana.infinite.framework.cache.common.config.domain.GlobalCacheConfig;
import io.adana.infinite.framework.cache.common.config.provider.ConfigProvider;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.common.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.common.core.manager.CacheManager;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.support.config.CacheAnnotationConfig;
import io.adana.infinite.framework.cache.common.core.support.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.common.core.support.config.PenetrationProtectConfig;
import io.adana.infinite.framework.cache.common.core.support.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.common.core.template.QuickJavaConfig;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-17 15:42
 * @version: 1.0
 */
@Slf4j
public class DefaultCacheResolver<K, V> implements CacheResolver<K, V> {

    private final CacheManager<K, V> cacheManager;

    private final ConfigProvider<K, V> configProvider;

    private final GlobalCacheConfig globalCacheConfig;

    public DefaultCacheResolver(CacheManager<K, V> cacheManager, ConfigProvider<K, V> configProvider, GlobalCacheConfig globalCacheConfig) {
        this.cacheManager = cacheManager;
        this.configProvider = configProvider;
        this.globalCacheConfig = globalCacheConfig;
    }

    @Override
    public Cache<K, V> resolveCache(CacheInvokeContext<K, V> invokeContext, CacheAnnotationConfig<K, V> annoConfig, ConfigMap<K, V> configMap) {
        Cache<K, V> cache = annoConfig.getCache();
        if (cache != null) {
            return cache;
        }

        if (annoConfig instanceof CacheExtendAnnotationConfig) {
            cache = createCacheByCacheExtendConfig((CacheExtendAnnotationConfig<K, V>) annoConfig, invokeContext);
        } else if ((annoConfig instanceof CacheInvalidateAnnoConfig) || (annoConfig instanceof CacheUpdateAnnoConfig)) {
            cache = cacheManager.getCache(annoConfig.getGroup(), annoConfig.getName());
            if (cache == null) {
                CacheExtendAnnotationConfig<K, V> cac = configMap.getByCacheName(annoConfig.getGroup(), annoConfig.getName());
                if (cac == null) {
                    String message = "can't find cache definition with area=" + annoConfig.getGroup()
                            + " name=" + annoConfig.getName() +
                            ", specified in " + annoConfig.getDefineMethod();
                    CacheConfigException e = new CacheConfigException(message);
                    log.error("Cache operation aborted because can't find cached definition", e);
                    return null;
                }
                cache = createCacheByCacheExtendConfig(cac, invokeContext);
            }
        }
        annoConfig.setCache(cache);
        return cache;
    }

    private Cache<K, V> createCacheByCacheExtendConfig(CacheExtendAnnotationConfig<K, V> ac, CacheInvokeContext<K, V> invokeContext) {
        String group = ac.getGroup();
        String cacheName = ac.getName();
        if (CacheConstant.isUndefined(cacheName)) {
            cacheName = configProvider.createCacheNameGenerator(invokeContext.getHiddenPackages())
                    .generateCacheName(invokeContext.getMethod(), invokeContext.getTargetObject());
        }
        return createOrGetCache(ac, group, cacheName);
    }

    private Cache<K, V> createOrGetCache(CacheExtendAnnotationConfig<K, V> cac, String area, String cacheName) {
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







