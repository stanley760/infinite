package io.adana.infinite.gateway.gray;

import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/**
 * 灰度路由决策器：为一次请求决定目标版本。
 *
 * <p>优先级（从高到低）：
 *
 * <ol>
 *   <li>请求显式携带 header[version]--调用方强制指定，不干预（保持既有行为）
 *   <li>规则中的 ForceRule 命中--白名单用户固定走指定版本
 *   <li>按 versions 权重随机--比例灰度
 *   <li>均不命中（无规则/未启用/versions 为空）--返回 empty，维持既有全量选择
 * </ol>
 *
 * @author stanley
 */
@RequiredArgsConstructor
public class GrayRouteResolver {

    private final GrayRuleRegistry registry;

    /** 决策结果：目标版本 + 来源（header/force/weight，用于日志与指标） + 是否严格回退 */
    public record Decision(String version, String source, boolean strict) {}

    /** 解析目标版本；empty 表示不做版本筛选（维持既有行为） */
    public Optional<Decision> resolve(String serviceId, HttpHeaders headers) {
        // 1. 显式 header 优先（既有行为）
        String explicit = headers.getFirst(GrayConstants.HEADER_VERSION);
        if (StringUtils.hasText(explicit)) {
            return Optional.of(new Decision(explicit, "header", false));
        }

        GrayRule rule = registry.get(serviceId);
        if (rule == null || !rule.isEnabled()) {
            return Optional.empty();
        }

        // 2. 强制规则（畸形规则直接跳过，降级到后续 force 规则/权重决策；
        //    version 为空也跳过，避免 Decision(null) 在负载均衡处触发 NPE）
        if (!CollectionUtils.isEmpty(rule.getForceRules())) {
            for (GrayRule.ForceRule forceRule : rule.getForceRules()) {
                if (!StringUtils.hasText(forceRule.getHeaderName())
                        || CollectionUtils.isEmpty(forceRule.getHeaderValues())
                        || !StringUtils.hasText(forceRule.getVersion())) {
                    continue;
                }
                String value = headers.getFirst(forceRule.getHeaderName());
                if (value != null && forceRule.getHeaderValues().contains(value)) {
                    return Optional.of(
                            new Decision(forceRule.getVersion(), "force", rule.isStrict()));
                }
            }
        }

        // 3. 权重随机
        List<GrayRule.VersionWeight> versions = rule.getVersions();
        if (!CollectionUtils.isEmpty(versions)) {
            long total = versions.stream().mapToLong(GrayRule.VersionWeight::getWeight).sum();
            if (total > 0) {
                long cursor = ThreadLocalRandom.current().nextLong(total);
                for (GrayRule.VersionWeight vw : versions) {
                    cursor -= vw.getWeight();
                    if (cursor < 0) {
                        return Optional.of(
                                new Decision(vw.getVersion(), "weight", rule.isStrict()));
                    }
                }
            }
        }
        return Optional.empty();
    }
}
