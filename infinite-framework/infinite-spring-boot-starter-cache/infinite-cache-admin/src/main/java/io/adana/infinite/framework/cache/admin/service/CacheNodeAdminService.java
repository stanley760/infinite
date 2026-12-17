package io.adana.infinite.framework.cache.admin.service;

import io.adana.infinite.framework.cache.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.config.ConfigMap;
import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.browser.CacheKeyBrowser;
import io.adana.infinite.framework.cache.core.browser.KeyPageResult;
import io.adana.infinite.framework.cache.core.browser.KeyValuePreview;
import io.adana.infinite.framework.cache.core.function.CacheMonitor;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.monitor.DefaultCacheMonitor;
import io.adana.infinite.framework.cache.core.support.AbstractCache;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.embedded.AbstractEmbeddedCache;
import io.adana.infinite.framework.cache.core.support.embedded.EmbeddedCacheConfig;
import io.adana.infinite.framework.cache.core.support.external.ExternalCacheConfig;
import io.adana.infinite.framework.cache.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.core.support.stat.CacheStat;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.cache.CacheNodeAdminApi;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceDetailDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceInfoDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyBrowseReqDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyPageDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheMethodDeclareDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatItemDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheValuePreviewDTO;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;

/**
 * 缓存节点实时查询门面（全部只读）。同时作为 {@link CacheNodeAdminApi} 的进程内实现， 由 Dubbo 导出器按应用名导出给管理端代理调用。
 *
 * @author stanley
 */
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class CacheNodeAdminService implements CacheNodeAdminApi {

    private final CacheManager cacheManager;
    private final ConfigMap configMap;
    private final List<CacheKeyBrowser> browsers;
    private final io.adana.infinite.framework.cache.admin.config.CacheConfigOverrideApplier
            overrideApplier;
    private final io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder
            governanceHolder;

    public CacheNodeAdminService(
            CacheManager cacheManager,
            ConfigMap configMap,
            List<CacheKeyBrowser> browsers,
            io.adana.infinite.framework.cache.admin.config.CacheConfigOverrideApplier
                    overrideApplier,
            io.adana.infinite.framework.cache.admin.governance.CacheGovernancePolicyHolder
                    governanceHolder) {
        this.cacheManager = cacheManager;
        this.configMap = configMap;
        this.browsers = browsers == null ? List.of() : browsers;
        this.overrideApplier = overrideApplier;
        this.governanceHolder = governanceHolder;
    }

    @Override
    public BaseResponse<Boolean> applyPolicies(
            io.adana.infinite.framework.common.system.cache.dto.CachePolicyApplyReqDTO req) {
        if (governanceHolder == null) {
            return BaseResponse.error("节点未启用治理（infinite.cache.admin.governance-enabled=false）");
        }
        try {
            io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO dto =
                    new io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO();
            dto.setAppName(req.getAppName());
            dto.setMode(req.getMode());
            dto.setPolicies(req.getPolicies());
            governanceHolder.applyFullState(dto);
            if (req.isBroadcast()) {
                governanceHolder.broadcast(dto);
            }
            return BaseResponse.success(true);
        } catch (Exception e) {
            log.error("[cache-admin] applyPolicies error", e);
            return BaseResponse.error("治理策略应用失败: " + e.getMessage());
        }
    }

    @Override
    public BaseResponse<Boolean> applyOverrides(
            io.adana.infinite.framework.common.system.cache.dto.CacheOverrideApplyReqDTO req) {
        try {
            overrideApplier.applyFullState(req.getOverrides());
            if (req.isBroadcast()) {
                overrideApplier.broadcast(req.getOverrides());
            }
            return BaseResponse.success(true);
        } catch (Exception e) {
            log.error("[cache-admin] applyOverrides error", e);
            return BaseResponse.error("参数覆盖应用失败: " + e.getMessage());
        }
    }

    @Override
    public BaseResponse<List<CacheInstanceInfoDTO>> listInstances() {
        List<CacheInstanceInfoDTO> result = new ArrayList<>();
        Map<String, Map<String, Cache>> all = cacheManager.getAllCaches();
        all.forEach(
                (group, map) ->
                        map.forEach((name, cache) -> result.add(buildInfo(group, name, cache))));
        return BaseResponse.success(result);
    }

    @Override
    public BaseResponse<CacheInstanceDetailDTO> getInstanceDetail(String group, String cacheName) {
        Cache cache = cacheManager.getCache(group, cacheName);
        if (cache == null) {
            return BaseResponse.error("缓存实例不存在: " + group + "/" + cacheName);
        }
        CacheInstanceDetailDTO detail = new CacheInstanceDetailDTO();
        BeanUtils.copyProperties(buildInfo(group, cacheName, cache), detail);
        detail.setDeclareMethods(findDeclareMethods(group, cacheName));
        detail.setCurrentStats(currentStats(cache));
        return BaseResponse.success(detail);
    }

    @Override
    public BaseResponse<CacheKeyPageDTO> browseKeys(CacheKeyBrowseReqDTO req) {
        try {
            Cache target =
                    resolveTarget(
                            req.getGroup(),
                            req.getCacheName(),
                            Boolean.TRUE.equals(req.getLocal()));
            if (target == null) {
                return BaseResponse.error("缓存实例不存在: " + req.getGroup() + "/" + req.getCacheName());
            }
            CacheKeyBrowser browser = findBrowser(target);
            if (browser == null) {
                return BaseResponse.error("该缓存类型暂不支持 key 浏览");
            }
            KeyPageResult result =
                    browser.browse(
                            target,
                            req.getPattern(),
                            req.getCursor(),
                            req.getLimit() == null ? 100 : req.getLimit());
            return BaseResponse.success(toKeyPage(result));
        } catch (Exception e) {
            log.error("[cache-admin] browseKeys error", e);
            return BaseResponse.error("key 浏览失败: " + e.getMessage());
        }
    }

    @Override
    public BaseResponse<CacheValuePreviewDTO> previewValue(
            String group, String cacheName, String key) {
        try {
            Cache target = resolveTarget(group, cacheName, false);
            if (target == null) {
                return BaseResponse.error("缓存实例不存在: " + group + "/" + cacheName);
            }
            CacheKeyBrowser browser = findBrowser(target);
            if (browser == null) {
                return BaseResponse.error("该缓存类型暂不支持值预览");
            }
            return BaseResponse.success(toPreview(browser.preview(target, key)));
        } catch (Exception e) {
            log.error("[cache-admin] previewValue error", e);
            return BaseResponse.error("值预览失败: " + e.getMessage());
        }
    }

    // ---------- 实例元数据 ----------

    private CacheInstanceInfoDTO buildInfo(String group, String name, Cache cache) {
        AbstractCache abs = CacheUtil.getAbstractCache(cache);
        CacheInstanceInfoDTO dto = new CacheInstanceInfoDTO();
        dto.setGroup(group);
        dto.setCacheName(name);
        if (abs instanceof MultiLevelCache mlc) {
            dto.setCacheType("MIXED");
            Cache[] subs = mlc.getCaches();
            AbstractCache local = CacheUtil.getAbstractCache(subs[0]);
            AbstractCache remote = CacheUtil.getAbstractCache(subs[1]);
            dto.setClientType(clientType(remote));
            fillConfig(dto, remote.config());
            if (local.config() instanceof EmbeddedCacheConfig ec) {
                dto.setLocalLimit(ec.getLimit());
            }
        } else if (abs instanceof AbstractEmbeddedCache) {
            dto.setCacheType("LOCAL");
            dto.setClientType(clientType(abs));
            fillConfig(dto, abs.config());
        } else {
            dto.setCacheType("REMOTE");
            dto.setClientType(clientType(abs));
            fillConfig(dto, abs.config());
        }
        return dto;
    }

    private void fillConfig(CacheInstanceInfoDTO dto, CacheConfig config) {
        dto.setExpireAfterWriteMs(config.getExpireAfterWriteIn());
        dto.setExpireAfterAccessMs(config.getExpireAfterAccessIn());
        dto.setCacheNullValue(config.isCacheNullValue());
        dto.setPenetrationProtect(config.isCachePenetrationProtect());
        if (config instanceof ExternalCacheConfig ec) {
            dto.setKeyPrefix(ec.getKeyPrefix());
            dto.setBroadcastChannel(ec.getBroadcastChannel());
        }
        if (config instanceof EmbeddedCacheConfig ec) {
            dto.setLocalLimit(ec.getLimit());
        }
    }

    /** 按实现类名映射客户端类型，避免 admin 模块对客户端模块的编译期强依赖 */
    private String clientType(AbstractCache abs) {
        String n = abs.getClass().getSimpleName();
        return switch (n) {
            case "CaffeineCache" -> "caffeine";
            case "LinkedHashMapCache" -> "linkedHashMap";
            case "JedisCache" -> "jedis";
            case "LettuceRedisCache" -> "lettuce";
            case "RedissonCache" -> "redisson";
            case "RedisSpringDataCache" -> "springdata";
            default -> n;
        };
    }

    // ---------- 方法声明 ----------

    private List<CacheMethodDeclareDTO> findDeclareMethods(String group, String cacheName) {
        if (configMap == null) {
            return List.of();
        }
        List<CacheMethodDeclareDTO> list = new ArrayList<>();
        Map<String, CacheInvokeConfig> snapshot = configMap.getMethodInfoSnapshot();
        snapshot.forEach(
                (methodKey, invokeConfig) -> {
                    CacheExtendAnnotationConfig ext = invokeConfig.getCacheExtendAnnotationConfig();
                    if (ext == null
                            || !group.equals(ext.getGroup())
                            || !cacheName.equals(ext.getName())) {
                        return;
                    }
                    CacheMethodDeclareDTO d = new CacheMethodDeclareDTO();
                    Method m = ext.getDefineMethod();
                    d.setMethod(
                            m != null
                                    ? m.getDeclaringClass().getSimpleName() + "#" + m.getName()
                                    : methodKey);
                    d.setKeyExpression(ext.getKey());
                    d.setCondition(ext.getCondition());
                    if (ext.getExpire() != Integer.MIN_VALUE) {
                        TimeUnit tu =
                                ext.getTimeUnit() != null ? ext.getTimeUnit() : TimeUnit.SECONDS;
                        d.setExpireMs(tu.toMillis(ext.getExpire()));
                    }
                    d.setCacheType(ext.getCacheType() != null ? ext.getCacheType().name() : null);
                    d.setEnabled(ext.isEnabled());
                    d.setCacheNullValue(ext.isCacheNullValue());
                    list.add(d);
                });
        return list;
    }

    // ---------- 当前统计 ----------

    private List<CacheStatItemDTO> currentStats(Cache cache) {
        List<CacheStatItemDTO> list = new ArrayList<>();
        AbstractCache abs = CacheUtil.getAbstractCache(cache);
        collectMonitors(abs.config(), list);
        if (abs instanceof MultiLevelCache mlc) {
            for (Cache sub : mlc.getCaches()) {
                collectMonitors(CacheUtil.getAbstractCache(sub).config(), list);
            }
        }
        return list;
    }

    private void collectMonitors(CacheConfig config, List<CacheStatItemDTO> list) {
        for (CacheMonitor monitor : (List<CacheMonitor>) config.getMonitors()) {
            if (monitor instanceof DefaultCacheMonitor dm) {
                list.add(toStatItem(dm.getCacheStat()));
            }
        }
    }

    private CacheStatItemDTO toStatItem(CacheStat stat) {
        CacheStatItemDTO item = new CacheStatItemDTO();
        item.setGroup(stat.getGroup());
        item.setCacheName(stat.getCacheName());
        item.setGetHitCount(stat.getGetHitCount());
        item.setGetMissCount(stat.getGetMissCount());
        item.setGetExpireCount(stat.getGetExpireCount());
        item.setGetFailCount(stat.getGetFailCount());
        item.setPutSuccessCount(stat.getPutSuccessCount());
        item.setPutFailCount(stat.getPutFailCount());
        item.setRemoveSuccessCount(stat.getRemoveSuccessCount());
        item.setRemoveFailCount(stat.getRemoveFailCount());
        item.setLoadSuccessCount(stat.getLoadSuccessCount());
        item.setLoadFailCount(stat.getLoadFailCount());
        item.setAvgGetTime(stat.avgGetTime());
        item.setAvgPutTime(stat.avgPutTime());
        item.setAvgRemoveTime(stat.avgRemoveTime());
        item.setAvgLoadTime(stat.avgLoadTime());
        item.setHitRate(stat.hitRate());
        item.setQps(stat.qps());
        item.setPutTps(stat.putTps());
        return item;
    }

    // ---------- key 浏览 ----------

    /** MIXED 缓存默认浏览远程级；local=true 时浏览本地级 */
    private Cache resolveTarget(String group, String cacheName, boolean local) {
        Cache cache = cacheManager.getCache(group, cacheName);
        if (cache == null) {
            return null;
        }
        AbstractCache abs = CacheUtil.getAbstractCache(cache);
        if (abs instanceof MultiLevelCache mlc) {
            Cache[] subs = mlc.getCaches();
            return local ? subs[0] : subs[1];
        }
        return cache;
    }

    private CacheKeyBrowser findBrowser(Cache target) {
        for (CacheKeyBrowser browser : browsers) {
            if (browser.supports(target)) {
                return browser;
            }
        }
        return null;
    }

    private CacheKeyPageDTO toKeyPage(KeyPageResult result) {
        CacheKeyPageDTO dto = new CacheKeyPageDTO();
        List<CacheKeyPageDTO.KeyItem> items = new ArrayList<>();
        if (result.getKeys() != null) {
            for (KeyPageResult.KeyItem item : result.getKeys()) {
                CacheKeyPageDTO.KeyItem ki = new CacheKeyPageDTO.KeyItem();
                ki.setKey(item.getKey());
                ki.setTtlMillis(item.getTtlMillis());
                ki.setSizeBytes(item.getSizeBytes());
                items.add(ki);
            }
        }
        dto.setKeys(items);
        dto.setNextCursor(result.getNextCursor());
        dto.setHasMore(result.isHasMore());
        return dto;
    }

    private CacheValuePreviewDTO toPreview(KeyValuePreview preview) {
        CacheValuePreviewDTO dto = new CacheValuePreviewDTO();
        dto.setKey(preview.getKey());
        dto.setExists(preview.isExists());
        dto.setPreviewable(preview.isPreviewable());
        dto.setValueJson(preview.getValueJson());
        dto.setMessage(preview.getMessage());
        dto.setTruncated(preview.isTruncated());
        dto.setTtlMillis(preview.getTtlMillis());
        dto.setSizeBytes(preview.getSizeBytes());
        return dto;
    }
}
