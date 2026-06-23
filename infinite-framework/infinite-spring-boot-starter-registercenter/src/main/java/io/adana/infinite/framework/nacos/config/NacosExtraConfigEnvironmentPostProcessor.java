package io.adana.infinite.framework.nacos.config;

import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.framework.nacos.enums.EnvironmentEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * 自动加载 Nacos 共享/扩展配置的监听器。
 * <p>
 * 监听 {@link ApplicationEnvironmentPreparedEvent}，此时所有配置文件
 * （包括 profile-specific 的 application-dev.yml）和 spring.config.import
 * 均已加载完毕，可以正常读取 Nacos 地址等信息。
 * <p>
 * 自动加载 {@link EnvironmentEnum} 中定义的 {@code infinite-common.yml} 和
 * {@code infinite-microservice.yaml}，无需在每个微服务的 spring.config.import 中手动声明。
 * <p>
 * <b>为什么用 ApplicationListener 而不是 EnvironmentPostProcessor</b>：
 * EnvironmentPostProcessor 执行时 application-dev.yml 尚未加载，读不到 Nacos 地址；
 * ApplicationEnvironmentPreparedEvent 在所有配置文件加载后触发，正好满足需求。
 *
 * @author sakura
 */
@Slf4j
public class NacosExtraConfigEnvironmentPostProcessor
        implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        ConfigurableEnvironment environment = event.getEnvironment();

        // 1. 判断是否启用
        String nacosEnabled = environment.getProperty("spring.cloud.nacos.config.enabled", "true");
        if ("false".equalsIgnoreCase(nacosEnabled)) {
            log.info("[NacosExtraConfig] Nacos config disabled, skip loading extra configs");
            return;
        }

        // 2. 读取 Nacos 连接信息（此时 application-dev.yml 已加载，可正常读取）
        String activeProfile = environment.getProperty("spring.profiles.active", "dev");
        String serverAddr = environment.getProperty("spring.cloud.nacos.config.server-addr");

        if (StringUtils.isBlank(serverAddr)) {
            log.warn("[NacosExtraConfig] Nacos server-addr not configured, skip loading extra configs");
            return;
        }
        String username = environment.getProperty("spring.cloud.nacos.config.username",
                environment.getProperty("spring.cloud.nacos.username"));
        String password = environment.getProperty("spring.cloud.nacos.config.password",
                environment.getProperty("spring.cloud.nacos.password"));
        String contextPath = environment.getProperty("spring.cloud.nacos.config.context-path",
                environment.getProperty("spring.cloud.nacos.context-path"));
        String namespace = environment.getProperty("spring.cloud.nacos.config.namespace");
        String group = environment.getProperty("spring.cloud.nacos.config.group", "DEFAULT_GROUP");

        log.info("[NacosExtraConfig] Resolved Nacos connection: serverAddr={}, namespace={}, username={}, contextPath={}", serverAddr, namespace, username, contextPath);

        // 3. 解析环境枚举
        EnvironmentEnum envEnum;
        try {
            envEnum = EnvironmentEnum.valueOf(activeProfile);
        } catch (IllegalArgumentException e) {
            log.warn("[NacosExtraConfig] Unknown profile '{}', skip loading extra configs", activeProfile);
            return;
        }

        // 4. 构建配置属性
        CustomerNacosConfigProperties properties = new CustomerNacosConfigProperties();
        properties.setServerAddr(serverAddr);
        properties.setNamespace(namespace);
        properties.setContextPath(contextPath);
        properties.setUsername(username);
        properties.setPassword(password);
        properties.setGroup(group);
        properties.setEnv(envEnum);
        properties.envConfigInit();

        // 5. 加载配置
        NacosExtraConfigLoader loader = new NacosExtraConfigLoader(properties, null);
        try {
            org.springframework.core.env.CompositePropertySource composite = loader.loadExtraConfigs();
            if (composite != null && composite.getPropertySources().iterator().hasNext()) {
                environment.getPropertySources().addAfter("applicationConfig", composite);
                log.info("[NacosExtraConfig] Extra configs added to environment for profile: {}", activeProfile);
            }
        } catch (Exception e) {
            log.warn("[NacosExtraConfig] Failed to load extra configs: {}", e.getMessage());
        }
    }
}
