package io.adana.infinite.gateway.gray;

import java.util.List;
import lombok.Data;

/**
 * 单个服务的灰度规则，对应 Nacos 配置 infinite-gateway-gray-rules 中的一条 JSON。
 *
 * <p>示例：
 *
 * <pre>
 * {
 *   "serviceId": "infinite-system",
 *   "enabled": true,
 *   "fallback": "STRICT",
 *   "versions": [
 *     {"version": "v1", "weight": 90},
 *     {"version": "v2", "weight": 10}
 *   ],
 *   "forceRules": [
 *     {"headerName": "x-user-id", "headerValues": ["1", "2"], "version": "v2"}
 *   ]
 * }
 * </pre>
 *
 * @author stanley
 */
@Data
public class GrayRule {

    /** 服务名，需与路由 grayLb:// 的 host 一致 */
    private String serviceId;

    /** 是否启用；false 时该服务退回"仅 header 驱动"的既有行为 */
    private boolean enabled = true;

    /** 无匹配实例时的回退策略：ALL=回退全量实例（默认，兼容现状）；STRICT=返回空（网关 404） */
    private String fallback = "ALL";

    /** 各版本流量权重（比例灰度），权重均为非负整数 */
    private List<VersionWeight> versions;

    /** 强制规则：请求头命中即固定版本（白名单场景，优先级高于权重） */
    private List<ForceRule> forceRules;

    /** 是否严格模式 */
    public boolean isStrict() {
        return "STRICT".equalsIgnoreCase(fallback);
    }

    /** 版本权重 */
    @Data
    public static class VersionWeight {

        /** 目标版本，匹配实例 metadata[version] */
        private String version;

        /** 流量权重（相对值） */
        private int weight = 0;
    }

    /** 强制规则 */
    @Data
    public static class ForceRule {

        /** 请求头名，如 x-user-id */
        private String headerName;

        /** 命中值集合（精确匹配） */
        private List<String> headerValues;

        /** 命中后路由到的版本 */
        private String version;
    }
}
