package io.adana.infinite.framework.cache.util;

import io.adana.infinite.framework.cache.annotation.*;
import io.adana.infinite.framework.cache.config.*;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.enums.RefreshPolicy;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description:
 * @date 2025-06-19 17:43
 * @version 1.0
 */
public class CacheConfigUtil {
    private static <K, V> CacheExtendAnnotationConfig<K, V> parseCached(Method m) {
        Cached anno = m.getAnnotation(Cached.class);
        if (anno == null) {
            return null;
        }
        CacheExtendAnnotationConfig<K, V> cc = new CacheExtendAnnotationConfig<>();
        cc.setGroup(anno.group());
        cc.setName(anno.name());
        cc.setCacheType(anno.cacheType());
        cc.setSyncLocal(anno.syncLocal());
        cc.setEnabled(anno.enabled());
        cc.setTimeUnit(anno.timeUnit());
        cc.setExpire(anno.expire());
        cc.setLocalExpire(anno.localExpire());
        cc.setLocalLimit(anno.localLimit());
        cc.setCacheNullValue(anno.cacheNullValue());
        cc.setCondition(anno.condition());
        cc.setPostCondition(anno.postCondition());
        cc.setSerialPolicy(anno.serialPolicy());
        cc.setKeyConvertor(anno.keyConvertor());
        cc.setKey(anno.key());
        cc.setDefineMethod(m);

        CacheRefresh cacheRefresh = m.getAnnotation(CacheRefresh.class);
        if (cacheRefresh != null) {
            RefreshPolicy policy = parseRefreshPolicy(cacheRefresh);
            cc.setRefreshPolicy(policy);
        }

        CachePenetrationProtect protectAnno = m.getAnnotation(CachePenetrationProtect.class);
        if (protectAnno != null) {
            PenetrationProtectConfig protectConfig = parsePenetrationProtectConfig(protectAnno);
            cc.setPenetrationProtectConfig(protectConfig);
        }

        return cc;
    }

    public static PenetrationProtectConfig parsePenetrationProtectConfig(
            CachePenetrationProtect protectAnno) {
        PenetrationProtectConfig protectConfig = new PenetrationProtectConfig();
        protectConfig.setPenetrationProtect(protectAnno.value());
        if (!CacheConstant.isUndefined(protectAnno.timeout())) {
            long timeout = protectAnno.timeUnit().toMillis(protectAnno.timeout());
            protectConfig.setPenetrationProtectTimeout(Duration.ofMillis(timeout));
        }
        return protectConfig;
    }

    public static RefreshPolicy parseRefreshPolicy(CacheRefresh cacheRefresh) {
        RefreshPolicy policy = new RefreshPolicy();
        TimeUnit t = cacheRefresh.timeUnit();
        policy.setRefreshTime(t.toMillis(cacheRefresh.refresh()));
        if (!CacheConstant.isUndefined(cacheRefresh.expireRefreshAfterLastAccess())) {
            policy.setExpireRefreshAfterLastAccess(
                    t.toMillis(cacheRefresh.expireRefreshAfterLastAccess()));
        }
        if (!CacheConstant.isUndefined(cacheRefresh.refreshLockTimeout())) {
            policy.setRefreshLockTimeout(t.toMillis(cacheRefresh.refreshLockTimeout()));
        }
        return policy;
    }

    public static <K, V> List<CacheInvalidateAnnotationConfig<K, V>> parseCacheInvalidates(
            Method m) {
        List<CacheInvalidateAnnotationConfig<K, V>> annoList = null;
        CacheInvalidate ci = m.getAnnotation(CacheInvalidate.class);
        if (ci != null) {
            annoList = new ArrayList<>(1);
            annoList.add(createCacheInvalidateAnnoConfig(ci, m));
        } else {
            CacheInvalidateContainer cic = m.getAnnotation(CacheInvalidateContainer.class);
            if (cic != null) {
                CacheInvalidate[] cacheInvalidates = cic.value();
                annoList = new ArrayList<>(cacheInvalidates.length);
                for (CacheInvalidate cacheInvalidate : cacheInvalidates) {
                    annoList.add(createCacheInvalidateAnnoConfig(cacheInvalidate, m));
                }
            }
        }
        return annoList;
    }

    private static <K, V> CacheInvalidateAnnotationConfig<K, V> createCacheInvalidateAnnoConfig(
            CacheInvalidate anno, Method m) {
        CacheInvalidateAnnotationConfig<K, V> cc = new CacheInvalidateAnnotationConfig<>();
        cc.setGroup(anno.group());
        cc.setName(anno.name());
        if (cc.getName() == null || cc.getName().trim().isEmpty()) {
            throw new CacheConfigException(
                    "name is required for @CacheInvalidate: "
                            + m.getClass().getName()
                            + "."
                            + m.getName());
        }
        cc.setKey(anno.key());
        cc.setCondition(anno.condition());
        cc.setMulti(anno.multi());
        cc.setDefineMethod(m);
        return cc;
    }

    private static <K, V> CacheUpdateAnnotationConfig<K, V> parseCacheUpdate(Method m) {
        CacheUpdate anno = m.getAnnotation(CacheUpdate.class);
        if (anno == null) {
            return null;
        }
        CacheUpdateAnnotationConfig<K, V> cc = new CacheUpdateAnnotationConfig<>();
        cc.setGroup(anno.group());
        cc.setName(anno.name());
        if (cc.getName() == null || cc.getName().trim().isEmpty()) {
            throw new CacheConfigException(
                    "name is required for @CacheUpdate: "
                            + m.getClass().getName()
                            + "."
                            + m.getName());
        }
        cc.setKey(anno.key());
        cc.setValue(anno.value());
        if (cc.getValue() == null || cc.getValue().trim().isEmpty()) {
            throw new CacheConfigException(
                    "value is required for @CacheUpdate: "
                            + m.getClass().getName()
                            + "."
                            + m.getName());
        }
        cc.setCondition(anno.condition());
        cc.setMulti(anno.multi());
        cc.setDefineMethod(m);
        return cc;
    }

    private static boolean parseEnableCache(Method m) {
        EnableCache anno = m.getAnnotation(EnableCache.class);
        return anno != null;
    }

    public static <K, V> boolean parse(CacheInvokeConfig<K, V> cac, Method method) {
        boolean hasAnnotation = false;
        CacheExtendAnnotationConfig<K, V> cachedConfig = parseCached(method);
        if (cachedConfig != null) {
            cac.setCacheExtendAnnotationConfig(cachedConfig);
            hasAnnotation = true;
        }
        boolean enable = parseEnableCache(method);
        if (enable) {
            cac.setEnableCacheContext(true);
            hasAnnotation = true;
        }
        List<CacheInvalidateAnnotationConfig<K, V>> invalidateAnnoConfigs =
                parseCacheInvalidates(method);
        if (invalidateAnnoConfigs != null) {
            cac.setInvalidateAnnoConfigs(invalidateAnnoConfigs);
            hasAnnotation = true;
        }
        CacheUpdateAnnotationConfig<K, V> updateAnnoConfig = parseCacheUpdate(method);
        if (updateAnnoConfig != null) {
            cac.setUpdateAnnoConfig(updateAnnoConfig);
            hasAnnotation = true;
        }

        if (cachedConfig != null && (invalidateAnnoConfigs != null || updateAnnoConfig != null)) {
            throw new CacheConfigException(
                    "@Cached can't coexists with @CacheInvalidate or @CacheUpdate: " + method);
        }

        return hasAnnotation;
    }
}
