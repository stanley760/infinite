package io.adana.infinite.gateway.config;

import com.alibaba.csp.sentinel.config.SentinelConfig;
import com.alibaba.csp.sentinel.init.InitExecutor;
import com.alibaba.csp.sentinel.transport.config.TransportConfig;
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
 * <h3>为什么必须同时使用 {@code System.setProperty()} 和 {@code SentinelConfig.setConfig()}</h3>
 *
 * <p>Sentinel 1.8.8 的配置读取链路如下：
 *
 * <ol>
 *   <li>{@code SentinelConfigLoader} 在类加载的 static 块中，一次性将 {@code System.getProperties()} 拷贝到内部
 *       Properties
 *   <li>{@code SentinelConfig} 在类加载的 static 块中，一次性将上述 Properties 拷贝到 {@code props} Map
 *   <li>此后所有组件（如 {@code TransportConfig.getConsoleServerList()}）通过 {@code
 *       SentinelConfig.getConfig(key)} 读取 {@code props} Map
 * </ol>
 *
 * <p>因此：
 *
 * <ul>
 *   <li>{@code System.setProperty()} — 仅在 {@code SentinelConfigLoader} 尚未加载时生效；若已加载则对 {@code props}
 *       无效
 *   <li>{@code SentinelConfig.setConfig()} — 直接写入 {@code props} Map，无论类是否已加载都生效
 * </ul>
 *
 * <p>两者同时使用以覆盖所有时序场景：{@code setConfig()} 为主，{@code System.setProperty()} 为辅。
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
            // Set app name before initialization
            if (!appName.isEmpty()) {
                System.setProperty("project.name", appName);
                SentinelConfig.setConfig(SentinelConfig.PROJECT_NAME_PROP_KEY, appName);
                SentinelConfig.setConfig(SentinelConfig.APP_NAME_PROP_KEY, appName);
            }
            // Set transport config
            if (!dashboard.isEmpty()) {
                System.setProperty("csp.sentinel.dashboard.server", dashboard);
                SentinelConfig.setConfig(TransportConfig.CONSOLE_SERVER, dashboard);
            }
            if (!port.isEmpty()) {
                // 修正：Sentinel 命令端口属性为 csp.sentinel.api.port（TransportConfig.SERVER_PORT）
                System.setProperty(TransportConfig.SERVER_PORT, port);
                SentinelConfig.setConfig(TransportConfig.SERVER_PORT, port);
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
