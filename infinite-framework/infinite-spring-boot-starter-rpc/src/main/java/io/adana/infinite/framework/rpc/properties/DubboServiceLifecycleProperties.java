package io.adana.infinite.framework.rpc.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Dubbo 服务生命周期管理配置属性
 *
 * @author infinite
 */
@ConfigurationProperties(prefix = "infinite.rpc.lifecycle")
public class DubboServiceLifecycleProperties {

    /**
     * 是否启用服务生命周期管理功能
     */
    private boolean enabled = true;

    /**
     * 启动时是否自动上线所有服务
     */
    private boolean autoOnline = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAutoOnline() {
        return autoOnline;
    }

    public void setAutoOnline(boolean autoOnline) {
        this.autoOnline = autoOnline;
    }
}
