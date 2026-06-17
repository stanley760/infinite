package io.adana.infinite.framework.rpc.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Dubbo RPC 增强配置属性
 * <p>
 * 对应 YAML 配置前缀: infinite.rpc
 * </p>
 * <p>
 * 配置示例：
 * <pre>
 * infinite:
 *   rpc:
 *     lifecycle:
 *       enabled: true
 *     metrics:
 *       enabled: true
 *     sentinel:
 *       enabled: true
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
@ConfigurationProperties(prefix = "infinite.rpc")
public class DubboServiceLifecycleProperties {

    /**
     * 服务生命周期管理配置
     */
    private Lifecycle lifecycle = new Lifecycle();

    /**
     * Metrics 指标监控配置
     */
    private Metrics metrics = new Metrics();

    /**
     * Sentinel 限流降级配置
     */
    private Sentinel sentinel = new Sentinel();

    /**
     * RPC 访问日志配置
     */
    private AccessLog accessLog = new AccessLog();

    /**
     * 优雅停机配置
     */
    private GracefulShutdown gracefulShutdown = new GracefulShutdown();

    /**
     * 序列化配置
     */
    private Serialization serialization = new Serialization();

    @Data
    public static class Lifecycle {
        /**
         * 是否启用服务生命周期管理功能
         */
        private boolean enabled = true;

        /**
         * 启动时是否自动上线所有服务
         */
        private boolean autoOnline = true;
    }

    @Data
    public static class Metrics {
        /**
         * 是否启用 Micrometer 指标收集
         */
        private boolean enabled = true;

        /**
         * 是否启用 Prometheus 端点 (/actuator/prometheus)
         */
        private boolean prometheusEnabled = true;
    }

    @Data
    public static class Sentinel {
        /**
         * 是否启用 Sentinel Dubbo3 适配器
         * <p>
         * 开启后 Provider/Consumer 侧自动接入 Sentinel 限流降级。
         * 规则通过 Sentinel Dashboard 或 Nacos 数据源配置。
         * </p>
         */
        private boolean enabled = true;
    }

    @Data
    public static class AccessLog {
        /**
         * 是否启用 RPC 访问日志
         * <p>
         * 开启后每次 RPC 调用记录接口、方法、耗时、结果状态。
         * </p>
         */
        private boolean enabled = true;
    }

    @Data
    public static class GracefulShutdown {
        /**
         * 是否启用优雅停机
         * <p>
         * 开启后在 Spring 容器关闭时先下线 Dubbo 服务，
         * 再等待在途请求完成后才退出。
         * </p>
         */
        private boolean enabled = true;

        /**
         * 等待在途请求完成的超时时间（毫秒）
         * <p>
         * 默认 30 秒。超时后强制退出。
         * </p>
         */
        private long timeoutMs = 30000;
    }

    @Data
    public static class Serialization {
        /**
         * 首选序列化方式
         * <p>
         * 可选值：hessian2（默认）、fastjson2
         * <ul>
         *   <li>hessian2 — Dubbo 协议默认，二进制序列化，性能高</li>
         *   <li>fastjson2 — Dubbo 3.x 推荐，JSON 二进制格式，安全性更好，跨语言兼容</li>
         * </ul>
         * </p>
         * <p>
         * 对应 Dubbo 配置：dubbo.protocol.prefer-serialization
         * </p>
         */
        private String prefer = "hessian2";

        /**
         * 是否启用序列化安全检查
         * <p>
         * 开启后自动注册业务包前缀到 Dubbo 的序列化白名单，
         * 防止反序列化攻击。默认关闭，建议生产环境开启。
         * </p>
         */
        private boolean securityCheckEnabled = false;

        /**
         * 序列化白名单包前缀
         * <p>
         * 仅在 securityCheckEnabled=true 时生效。
         * 默认包含 io.adana 包前缀，可追加自定义包。
         * </p>
         */
        private String[] allowList = {"io.adana"};

        /**
         * 序列化黑名单类名
         * <p>
         * 仅在 securityCheckEnabled=true 时生效。
         * 优先级高于白名单，匹配的类无论是否在白名单中都不允许反序列化。
         * </p>
         */
        private String[] blockList = {};
    }
}
