package io.adana.infinite.gateway.config;

import com.alibaba.csp.sentinel.init.InitExecutor;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Sentinel 急切初始化配置。
 *
 * <p>spring-cloud-alibaba-sentinel-gateway 默认懒初始化（首次请求时才初始化）， 导致 Dashboard 看不到已启动的 Gateway 应用。 此配置在
 * Spring 容器启动后立即初始化 Sentinel，使心跳及时发送到 Dashboard。
 *
 * <p>使用 {@link EnvironmentAware} + {@code environment.getProperty()} 读取配置， 避免因 {@code @Value}
 * 绑定时机问题导致 Nacos 扩展配置（如 infinite-microservice.yml） 中的值无法注入。
 *
 * @author stanley
 */
@Configuration
public class SentinelEagerInitConfig implements EnvironmentAware {

    private static final Logger logger = LoggerFactory.getLogger(SentinelEagerInitConfig.class);

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void init() {
        String appName = environment.getProperty("spring.application.name", "");
        String dashboard = environment.getProperty("spring.cloud.sentinel.transport.dashboard", "");
        String port = environment.getProperty("spring.cloud.sentinel.transport.port", "8719");

        try {
            // Set app name before initialization (Sentinel reads "project.name" system property)
            if (!appName.isEmpty()) {
                System.setProperty("project.name", appName);
            }
            // Set transport config
            if (!dashboard.isEmpty()) {
                System.setProperty("csp.sentinel.dashboard.server", dashboard);
            }
            if (!port.isEmpty()) {
                System.setProperty("csp.sentinel.heartbeat.client.port", port);
            }
            // Trigger eager initialization of Sentinel
            InitExecutor.doInit();
            logger.info(
                    "[Sentinel] Eager initialization completed for app: {}, dashboard: {}",
                    appName,
                    dashboard);
        } catch (Exception e) {
            logger.warn("[Sentinel] Eager initialization failed", e);
        }
    }
}
