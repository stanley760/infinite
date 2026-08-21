package io.adana.infinite.framework.rpc.properties;

import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Dubbo RPC 增强配置属性
 *
 * <p>对应 YAML 配置前缀: infinite.rpc
 *
 * <p>配置示例：
 *
 * <pre>
 * infinite:
 *   rpc:
 *     lifecycle:
 *       enabled: true
 *     metrics:
 *       enabled: true
 *     sentinel:
 *       enabled: true
 *       datasource-enabled: true
 *     access-log:
 *       enabled: true
 *     graceful-shutdown:
 *       enabled: true
 *       timeout: 30s
 * </pre>
 *
 * @author infinite
 */
@Data
@Validated
@ConfigurationProperties(prefix = "infinite.rpc")
public class DubboServiceLifecycleProperties {

    /** 服务生命周期管理配置 */
    private Lifecycle lifecycle = new Lifecycle();

    /** Metrics 指标监控配置 */
    private Metrics metrics = new Metrics();

    /** Sentinel 限流降级配置 */
    private Sentinel sentinel = new Sentinel();

    /** RPC 访问日志配置 */
    private AccessLog accessLog = new AccessLog();

    /** 优雅停机配置 */
    private GracefulShutdown gracefulShutdown = new GracefulShutdown();

    /** 序列化配置 */
    private Serialization serialization = new Serialization();

    /** 上下文传播配置 */
    private ContextPropagation contextPropagation = new ContextPropagation();

    @Data
    public static class Lifecycle {
        /** 是否启用服务生命周期管理功能 */
        private boolean enabled = true;

        /** 启动时是否自动上线所有服务 */
        private boolean autoOnline = true;
    }

    @Data
    public static class Metrics {
        /**
         * 是否启用 Dubbo 内部 Metrics 收集
         *
         * <p>设为 false 时通过 ApplicationConfig 注入 {@code dubbo.metrics.enabled=false}， 禁用 Dubbo
         * 内部指标收集（Filter、Collector 不激活）。 指标暴露依赖 dubbo-metrics-default + micrometer（classpath 存在时经
         * /actuator/prometheus 输出）。
         */
        private boolean enabled = true;
    }

    @Data
    public static class Sentinel {
        /**
         * 是否启用 Sentinel Dubbo3 适配器
         *
         * <p>开启后 Provider/Consumer 侧自动接入 Sentinel 限流降级。 规则通过 Sentinel Dashboard 或 Nacos 数据源配置。
         */
        private boolean enabled = true;

        /**
         * 是否按约定自动装配 Nacos 规则数据源（flow + degrade）
         *
         * <p>开启后自动注册 {@code spring.cloud.sentinel.datasource.{flow,degrade}.nacos.*}： dataId 约定
         * {@code ${spring.application.name}-{ruleType}-rules}，groupId {@code SENTINEL_GROUP}。
         * 业务服务仅需在 Nacos 配置对应规则 JSON，无需在本地 yml 重复数据源样板。
         *
         * <p>用户已为某 rule-type 显式配置数据源时，该类型不自动装配（显式配置优先）。 前提：classpath 存在
         * spring-cloud-starter-alibaba-sentinel（数据源的真正创建由其 SentinelDataSourceHandler 完成）。
         */
        private boolean datasourceEnabled = true;
    }

    @Data
    public static class AccessLog {
        /**
         * 是否启用 RPC 访问日志
         *
         * <p>开启后每次 RPC 调用记录接口、方法、耗时、结果状态。
         */
        private boolean enabled = true;
    }

    @Data
    public static class GracefulShutdown {
        /**
         * 是否启用优雅停机
         *
         * <p>开启后在 Spring 容器关闭时先下线 Dubbo 服务， 再等待在途请求完成后才退出。
         */
        private boolean enabled = true;

        /**
         * 等待在途请求完成的超时时间（毫秒）
         *
         * <p>默认 30 秒。超时后强制退出。最小允许 1000ms。
         */
        @Min(1000)
        private long timeoutMs = 30000;
    }

    @Data
    public static class ContextPropagation {
        /**
         * 是否启用 Consumer -> Provider 上下文传播
         *
         * <p>开启后 RPC 调用自动携带 traceId、用户身份、租户等 Attachment。 独立于 Web 环境与 {@code
         * infinite.rpc.lifecycle.*} 配置，纯 Dubbo Provider（非 Web 应用）同样生效。
         */
        private boolean enabled = true;
    }

    @Data
    public static class Serialization {
        /**
         * 首选序列化方式
         *
         * <p>可选值：fastjson2（默认）、hessian2
         *
         * <ul>
         *   <li>fastjson2 — Dubbo 3.x 推荐（Triple 协议原生），JSON 二进制格式，安全性更好，跨语言兼容
         *   <li>hessian2 — dubbo 协议默认，二进制序列化，性能高
         * </ul>
         *
         * <p>对应 Dubbo 配置：dubbo.protocol.prefer-serialization（协商机制， 切换期两种序列化并存）
         */
        private String prefer = "fastjson2";

        /**
         * 是否启用序列化安全检查
         *
         * <p>开启后自动注册业务包前缀到 Dubbo 的序列化白名单， 防止反序列化攻击。默认关闭，建议生产环境开启。
         */
        private boolean securityCheckEnabled = false;

        /**
         * 序列化白名单包前缀
         *
         * <p>仅在 securityCheckEnabled=true 时生效。 默认包含 io.adana 包前缀，可追加自定义包。
         */
        private String[] allowList = {"io.adana"};

        /**
         * 序列化黑名单类名
         *
         * <p>仅在 securityCheckEnabled=true 时生效。 优先级高于白名单，匹配的类无论是否在白名单中都不允许反序列化。
         */
        private String[] blockList = {};
    }
}
