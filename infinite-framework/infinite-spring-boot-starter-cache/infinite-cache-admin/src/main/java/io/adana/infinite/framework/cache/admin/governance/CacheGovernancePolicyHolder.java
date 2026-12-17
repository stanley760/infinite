package io.adana.infinite.framework.cache.admin.governance;

import com.alibaba.fastjson2.JSON;
import io.adana.infinite.framework.cache.core.manager.BroadcastManager;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.message.CacheMessage;
import io.adana.infinite.framework.common.system.cache.dto.CacheNamespacePolicyDTO;
import io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import lombok.extern.slf4j.Slf4j;

/**
 * 治理策略持有器（P3）：应用级策略快照 + 判定 + 广播收发 + 违例计数。
 *
 * <p>fail-open：从未拉取到策略（snapshot=null）时一律放行，管理面故障不拖垮业务面； 已有快照时按最后已知策略判定，心跳全量拉取自愈。
 *
 * <p>审批粒度为命名空间 group+name；模式 OBSERVE 只告警不拦截，ENFORCE 未审批绕过缓存。
 *
 * @author stanley
 */
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class CacheGovernancePolicyHolder {

    public static final String MODE_OBSERVE = "OBSERVE";
    public static final String MODE_ENFORCE = "ENFORCE";

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_APPROVED = 1;
    public static final int STATUS_REJECTED = 2;
    public static final int STATUS_DISABLED = 3;

    /** 判定结果 */
    public enum Decision {
        ALLOW,
        DENY,
        OBSERVE_VIOLATION
    }

    private final boolean governanceEnabled;
    private final CacheManager cacheManager;

    /** null = 从未加载（fail-open） */
    private volatile Snapshot snapshot;

    private final Set<BroadcastManager> listenerRegistered = ConcurrentHashMap.newKeySet();
    private final Map<String, AtomicLong> violations = new ConcurrentHashMap<>();

    public CacheGovernancePolicyHolder(boolean governanceEnabled, CacheManager cacheManager) {
        this.governanceEnabled = governanceEnabled;
        this.cacheManager = cacheManager;
    }

    private record Snapshot(String mode, Map<String, Integer> statuses) {}

    /** 应用策略全量清单（幂等） */
    public void applyFullState(CachePolicyListDTO dto) {
        if (dto == null) {
            return;
        }
        Map<String, Integer> statuses = new HashMap<>();
        if (dto.getPolicies() != null) {
            for (CacheNamespacePolicyDTO p : dto.getPolicies()) {
                statuses.put(
                        key(p.getGroup(), p.getCacheName()),
                        p.getStatus() == null ? STATUS_PENDING : p.getStatus());
            }
        }
        String mode = MODE_ENFORCE.equals(dto.getMode()) ? MODE_ENFORCE : MODE_OBSERVE;
        snapshot = new Snapshot(mode, statuses);
        ensureListeners();
        log.info(
                "[cache-admin] governance policy applied: mode={}, namespaces={}",
                mode,
                statuses.size());
    }

    public boolean isActive() {
        return governanceEnabled && snapshot != null;
    }

    /** 命名空间判定；未加载快照 fail-open 放行 */
    public Decision decide(String group, String cacheName) {
        Snapshot s = snapshot;
        if (!governanceEnabled || s == null) {
            return Decision.ALLOW;
        }
        Integer status = s.statuses().get(key(group, cacheName));
        if (status != null && status == STATUS_APPROVED) {
            return Decision.ALLOW;
        }
        return MODE_ENFORCE.equals(s.mode()) ? Decision.DENY : Decision.OBSERVE_VIOLATION;
    }

    public void recordViolation(String group, String cacheName) {
        String k = key(group, cacheName);
        long n = violations.computeIfAbsent(k, x -> new AtomicLong()).incrementAndGet();
        if (n % 100 == 1) {
            log.warn("[cache-admin] unapproved cache usage (observe mode): {} total={}", k, n);
        }
    }

    public Map<String, Long> violationCounts() {
        Map<String, Long> result = new HashMap<>();
        violations.forEach((k, v) -> result.put(k, v.get()));
        return result;
    }

    public String currentMode() {
        Snapshot s = snapshot;
        return s == null ? null : s.mode();
    }

    /** 经广播通道把策略全量清单同步到同应用其余节点 */
    public void broadcast(CachePolicyListDTO dto) {
        ensureListeners();
        String payload = JSON.toJSONString(dto);
        Set<String> groups = new HashSet<>();
        if (dto.getPolicies() != null) {
            for (CacheNamespacePolicyDTO p : dto.getPolicies()) {
                groups.add(p.getGroup());
            }
        }
        if (groups.isEmpty()) {
            Map<String, Map<String, io.adana.infinite.framework.cache.core.support.Cache>> all =
                    cacheManager.getAllCaches();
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
            message.setType(CacheMessage.TYPE_POLICY_REFRESH);
            message.setKeys(new Object[0]);
            message.setPolicyPayload(payload);
            bm.publish(message);
        }
    }

    /** 为所有现存广播管理器注册策略刷新监听（幂等） */
    public void ensureListeners() {
        Map<String, Map<String, io.adana.infinite.framework.cache.core.support.Cache>> all =
                cacheManager.getAllCaches();
        for (String group : all.keySet()) {
            BroadcastManager<Object, Object> bm = cacheManager.getBroadcastManager(group);
            if (bm != null && listenerRegistered.add(bm)) {
                bm.addConfigRefreshListener(this::onBroadcast);
            }
        }
    }

    private void onBroadcast(CacheMessage message) {
        if (message.getType() != CacheMessage.TYPE_POLICY_REFRESH) {
            return;
        }
        String payload = message.getPolicyPayload();
        if (payload == null || payload.isBlank()) {
            return;
        }
        try {
            applyFullState(JSON.parseObject(payload, CachePolicyListDTO.class));
        } catch (Throwable e) {
            log.error("[cache-admin] policy refresh parse/apply fail", e);
        }
    }

    private static String key(String group, String cacheName) {
        return group + "/" + cacheName;
    }
}
