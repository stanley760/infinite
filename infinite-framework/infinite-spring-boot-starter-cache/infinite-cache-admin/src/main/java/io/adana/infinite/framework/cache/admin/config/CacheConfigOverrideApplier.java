package io.adana.infinite.framework.cache.admin.config;

import com.alibaba.fastjson2.JSON;
import io.adana.infinite.framework.cache.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.config.ConfigMap;
import io.adana.infinite.framework.cache.core.CacheConfig;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.AbstractCache;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.cache.core.support.multi.MultiLevelCache;
import io.adana.infinite.framework.cache.core.util.CacheUtil;
import io.adana.infinite.framework.common.system.cache.dto.CacheConfigOverrideDTO;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

/**
 * 缓存参数覆盖应用器（P2）。
 *
 * <p>全量清单语义：清单内的缓存应用覆盖，清单外已覆盖的缓存回退基线。 首次覆盖前捕获基线（配置原值 + 方法级 enabled 原值），重置时写回。
 *
 * <p>仅热更新参数：写入 TTL / 缓存 null / 穿透保护 / 方法级启用。 本地容量与序列化策略不可热改，不在覆盖范围。
 *
 * @author stanley
 */
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class CacheConfigOverrideApplier {

    private final CacheManager cacheManager;
    private final ConfigMap configMap;

    /** cacheKey -> 各配置对象基线 */
    private final Map<String, List<ConfigBaseline>> baselines = new ConcurrentHashMap<>();

    /** cacheKey -> 方法级 enabled 基线 */
    private final Map<String, List<MethodBaseline>> methodBaselines = new ConcurrentHashMap<>();

    /** 当前已应用覆盖的 cacheKey */
    private final Set<String> appliedKeys = ConcurrentHashMap.newKeySet();

    /** 已注册配置刷新监听器的广播管理器（身份去重） */
    private final Set<BroadcastManager> listenerRegistered = ConcurrentHashMap.newKeySet();

    public CacheConfigOverrideApplier(CacheManager cacheManager, ConfigMap configMap) {
        this.cacheManager = cacheManager;
        this.configMap = configMap;
    }

    /** 应用覆盖全量清单（幂等） */
    public synchronized void applyFullState(List<CacheConfigOverrideDTO> overrides) {
        Map<String, CacheConfigOverrideDTO> desired = new HashMap<>();
        if (overrides != null) {
            for (CacheConfigOverrideDTO dto : overrides) {
                desired.put(key(dto.getGroup(), dto.getCacheName()), dto);
            }
        }
        for (String applied : new ArrayList<>(appliedKeys)) {
            if (!desired.containsKey(applied)) {
                restore(applied);
            }
        }
        for (CacheConfigOverrideDTO dto : desired.values()) {
            applyOne(dto);
        }
        ensureListeners();
    }

    /** 经广播通道把覆盖全量清单同步到同应用其余节点 */
    public void broadcast(List<CacheConfigOverrideDTO> overrides) {
        ensureListeners();
        String payload = JSON.toJSONString(overrides == null ? List.of() : overrides);
        Set<String> groups = new HashSet<>();
        if (overrides != null) {
            for (CacheConfigOverrideDTO dto : overrides) {
                groups.add(dto.getGroup());
            }
        }
        if (groups.isEmpty()) {
            Map<String, Map<String, Cache>> all = cacheManager.getAllCaches();
            groups.addAll(all.keySet());
        }
        for (String group : groups) {
            BroadcastManager<Object, Object> bm = cacheManager.getBroadcastManager(group);
            if (bm == null) {
                continue;
            }
            CacheMessage message = new CacheMessage();
            message.setSourceId(bm.getSourceId());
            message.setGroup(group);
            message.setCacheName("");
            message.setType(CacheMessage.TYPE_CONFIG_REFRESH);
            // 空数组而非 null：旧版本节点收到后走失效分支也是无害空操作
            message.setKeys(new Object[0]);
            message.setConfigPayload(payload);
            bm.publish(message);
        }
    }

    /** 为所有现存广播管理器注册配置刷新监听（幂等） */
    public void ensureListeners() {
        Map<String, Map<String, Cache>> all = cacheManager.getAllCaches();
        for (String group : all.keySet()) {
            BroadcastManager<Object, Object> bm = cacheManager.getBroadcastManager(group);
            if (bm != null && listenerRegistered.add(bm)) {
                bm.addConfigRefreshListener(this::onBroadcast);
            }
        }
    }

    private void onBroadcast(CacheMessage message) {
        String payload = message.getConfigPayload();
        if (payload == null || payload.isBlank()) {
            return;
        }
        try {
            List<CacheConfigOverrideDTO> overrides =
                    JSON.parseArray(payload, CacheConfigOverrideDTO.class);
            applyFullState(overrides);
            log.info(
                    "[cache-admin] config refresh applied via broadcast, group={}",
                    message.getGroup());
        } catch (Throwable e) {
            log.error("[cache-admin] config refresh parse/apply fail", e);
        }
    }

    private void applyOne(CacheConfigOverrideDTO dto) {
        String cacheKey = key(dto.getGroup(), dto.getCacheName());
        Cache cache = cacheManager.getCache(dto.getGroup(), dto.getCacheName());
        if (cache == null) {
            // 缓存可能尚未懒创建；心跳全量同步会再次尝试
            log.debug("[cache-admin] override target not created yet: {}", cacheKey);
            return;
        }
        List<CacheConfig> configs = configsOf(cache);
        baselines.computeIfAbsent(cacheKey, k -> capture(configs));
        for (CacheConfig config : configs) {
            if (dto.getExpireMs() != null) {
                config.setExpireAfterWriteIn(dto.getExpireMs());
            }
            if (dto.getCacheNullValue() != null) {
                config.setCacheNullValue(dto.getCacheNullValue());
            }
            if (dto.getPenetrationProtect() != null) {
                config.setCachePenetrationProtect(dto.getPenetrationProtect());
            }
            if (dto.getPenetrationProtectTimeoutMs() != null) {
                config.setPenetrationProtectTimeout(
                        Duration.ofMillis(dto.getPenetrationProtectTimeoutMs()));
            }
        }
        if (dto.getEnabled() != null && configMap != null) {
            List<MethodBaseline> mbs =
                    methodBaselines.computeIfAbsent(
                            cacheKey, k -> captureMethods(dto.getGroup(), dto.getCacheName()));
            // mbs 捕获了全部匹配方法；仅对基线内方法写覆盖，保证可回退
            for (MethodBaseline mb : mbs) {
                mb.ext.setEnabled(dto.getEnabled());
            }
        }
        appliedKeys.add(cacheKey);
        log.info("[cache-admin] override applied: {}", cacheKey);
    }

    private void restore(String cacheKey) {
        List<ConfigBaseline> cbs = baselines.remove(cacheKey);
        if (cbs != null) {
            for (ConfigBaseline cb : cbs) {
                cb.config.setExpireAfterWriteIn(cb.expire);
                cb.config.setCacheNullValue(cb.nullValue);
                cb.config.setCachePenetrationProtect(cb.protect);
                cb.config.setPenetrationProtectTimeout(cb.timeout);
            }
        }
        List<MethodBaseline> mbs = methodBaselines.remove(cacheKey);
        if (mbs != null) {
            for (MethodBaseline mb : mbs) {
                mb.ext.setEnabled(mb.enabled);
            }
        }
        appliedKeys.remove(cacheKey);
        log.info("[cache-admin] override restored to baseline: {}", cacheKey);
    }

    private List<CacheConfig> configsOf(Cache cache) {
        List<CacheConfig> configs = new ArrayList<>();
        AbstractCache abs = CacheUtil.getAbstractCache(cache);
        configs.add(abs.config());
        if (abs instanceof MultiLevelCache mlc) {
            for (Cache sub : mlc.getCaches()) {
                configs.add(CacheUtil.getAbstractCache(sub).config());
            }
        }
        return configs;
    }

    private List<ConfigBaseline> capture(List<CacheConfig> configs) {
        List<ConfigBaseline> list = new ArrayList<>();
        for (CacheConfig config : configs) {
            list.add(
                    new ConfigBaseline(
                            config,
                            config.getExpireAfterWriteIn(),
                            config.isCacheNullValue(),
                            config.isCachePenetrationProtect(),
                            config.getPenetrationProtectTimeout()));
        }
        return list;
    }

    private List<MethodBaseline> captureMethods(String group, String cacheName) {
        List<MethodBaseline> list = new ArrayList<>();
        if (configMap == null) {
            return list;
        }
        Map<String, CacheInvokeConfig> snapshot = configMap.getMethodInfoSnapshot();
        for (CacheInvokeConfig invokeConfig : snapshot.values()) {
            CacheExtendAnnotationConfig ext = invokeConfig.getCacheExtendAnnotationConfig();
            if (ext != null && group.equals(ext.getGroup()) && cacheName.equals(ext.getName())) {
                list.add(new MethodBaseline(ext, ext.isEnabled()));
            }
        }
        return list;
    }

    private static String key(String group, String cacheName) {
        return group + "/" + cacheName;
    }

    private record ConfigBaseline(
            CacheConfig config,
            Long expire,
            boolean nullValue,
            boolean protect,
            Duration timeout) {}

    private record MethodBaseline(CacheExtendAnnotationConfig ext, boolean enabled) {}
}
