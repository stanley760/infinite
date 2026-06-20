package io.adana.infinite.gateway.config;

import com.alibaba.csp.sentinel.init.InitExecutor;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Sentinel 急切初始化配置。
 * <p>
 * spring-cloud-alibaba-sentinel-gateway 默认懒初始化（首次请求时才初始化），
 * 导致 Dashboard 看不到已启动的 Gateway 应用。
 * 此配置在 Spring 容器启动后立即初始化 Sentinel，使心跳及时发送到 Dashboard。
 *
 * @author stanley
 */
@Configuration
public class SentinelEagerInitConfig {

    private static final Logger logger = LoggerFactory.getLogger(SentinelEagerInitConfig.class);

    @Value("${spring.application.name}")
    private String appName;

    @Value("${spring.cloud.sentinel.transport.dashboard:}")
    private String dashboard;

    @Value("${spring.cloud.sentinel.transport.port:8719}")
    private String port;

    @PostConstruct
    public void init() {
        try {
            // Set app name before initialization (Sentinel reads "project.name" system property)
            if (appName != null && !appName.isEmpty()) {
                System.setProperty("project.name", appName);
            }
            // Set transport config
            if (dashboard != null && !dashboard.isEmpty()) {
                System.setProperty("csp.sentinel.dashboard.server", dashboard);
            }
            if (port != null && !port.isEmpty()) {
                System.setProperty("csp.sentinel.heartbeat.client.port", port);
            }
            // Trigger eager initialization of Sentinel
            InitExecutor.doInit();
            logger.info("[Sentinel] Eager initialization completed for app: {}, dashboard: {}", appName, dashboard);
        } catch (Exception e) {
            logger.warn("[Sentinel] Eager initialization failed", e);
        }
    }
}
