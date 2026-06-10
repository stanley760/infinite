package io.adana.infinite.framework.rpc.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Dubbo 服务生命周期管理与监控配置属性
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
         * <p>
         * 开启后 Dubbo 3.2.x 的 dubbo-metrics-default 模块会自动注册 Filter，
         * 收集每个服务的请求数、QPS、RT、错误数等指标，
         * 并通过 DubboMetricsBinder 注册到 Spring Boot Micrometer。
         */
        private boolean enabled = true;

        /**
         * 是否启用 Prometheus 端点 (/actuator/prometheus)
         * <p>
         * 需要引入 micrometer-registry-prometheus 依赖。
         * 开启后可通过 Prometheus 采集 Dubbo 指标。
         */
        private boolean prometheusEnabled = true;
    }

    /**
     * @deprecated 使用 {@link #getLifecycle()}.isEnabled() 代替
     */
    @Deprecated
    public boolean isEnabled() {
        return lifecycle.enabled;
    }

    /**
     * @deprecated 使用 {@link #getLifecycle()}.setEnabled() 代替
     */
    @Deprecated
    public void setEnabled(boolean enabled) {
        lifecycle.enabled = enabled;
    }

    /**
     * @deprecated 使用 {@link #getLifecycle()}.isAutoOnline() 代替
     */
    @Deprecated
    public boolean isAutoOnline() {
        return lifecycle.autoOnline;
    }

    /**
     * @deprecated 使用 {@link #getLifecycle()}.setAutoOnline() 代替
     */
    @Deprecated
    public void setAutoOnline(boolean autoOnline) {
        lifecycle.autoOnline = autoOnline;
    }
}
