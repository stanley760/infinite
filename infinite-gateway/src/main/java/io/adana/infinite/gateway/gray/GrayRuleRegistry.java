package io.adana.infinite.gateway.gray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/**
 * 灰度规则内存注册表
 *
 * <p>Nacos 监听器（GrayRuleNacosConfig）在配置变更时全量刷新（不可变 Map 整体原子替换）， 负载均衡链路无锁读取。非法规则（缺
 * serviceId、负权重、重复版本、权重和为 0）在刷新时丢弃并告警。
 *
 * @author stanley
 */
@Slf4j
public class GrayRuleRegistry {

    private volatile Map<String, GrayRule> rules = Map.of();

    /** 全量替换（构建新的不可变 Map 后整体赋值，读端无空窗），返回被校验丢弃的规则数 */
    public int refresh(List<GrayRule> newRules) {
        if (CollectionUtils.isEmpty(newRules)) {
            rules = Map.of();
            return 0;
        }
        Map<String, GrayRule> validated = new HashMap<>();
        int discarded = 0;
        for (GrayRule rule : newRules) {
            String error = validate(rule);
            if (error != null) {
                log.warn(
                        "[GrayRule] 丢弃非法规则 serviceId={}: {}",
                        rule == null ? "null" : rule.getServiceId(),
                        error);
                discarded++;
                continue;
            }
            validated.put(rule.getServiceId(), rule);
        }
        rules = Collections.unmodifiableMap(validated);
        return discarded;
    }

    /** 获取服务规则；未配置返回 null */
    public GrayRule get(String serviceId) {
        return rules.get(serviceId);
    }

    /** 全部规则（只读视图，供查询端点） */
    public List<GrayRule> all() {
        return Collections.unmodifiableList(new ArrayList<>(rules.values()));
    }

    private String validate(GrayRule rule) {
        if (rule == null || !StringUtils.hasText(rule.getServiceId())) {
            return "serviceId 为空";
        }
        if (!CollectionUtils.isEmpty(rule.getVersions())) {
            long total = 0;
            Set<String> seen = new HashSet<>();
            for (GrayRule.VersionWeight vw : rule.getVersions()) {
                if (!StringUtils.hasText(vw.getVersion())) {
                    return "version 为空";
                }
                if (!seen.add(vw.getVersion())) {
                    return "version 重复: " + vw.getVersion();
                }
                if (vw.getWeight() < 0) {
                    return "weight 为负: " + vw.getVersion();
                }
                total += vw.getWeight();
            }
            if (total <= 0) {
                return "versions 权重总和为 0";
            }
        }
        return null;
    }
}
