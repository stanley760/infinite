package io.adana.infinite.framework.nacos.config;

import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.framework.nacos.enums.ConfigEnv;
import io.adana.infinite.framework.nacos.enums.EnvironmentEnum;
import io.adana.infinite.framework.nacos.util.NacosUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MapPropertySource;

import java.util.*;

/**
 * Spring Boot 3.x EnvironmentPostProcessor。
 * <p>
 * 在 spring.config.import 加载完 Nacos 主配置后，
 * 通过此 PostProcessor 加载 EnvironmentEnum 中定义的共享配置和扩展配置。
 * 使用 EnvironmentPostProcessor 而不是 PropertySourceLocator，
 * 因为 PropertySourceLocator 需要 bootstrap 上下文（Spring Boot 3.x 默认移除）。
 *
 * @author sakura
 */
@Slf4j
public class NacosExtraConfigEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "NACOS_EXTRA_CONFIG";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        // 从 environment 中读取配置，构建 CustomerNacosConfigProperties
        String activeProfile = environment.getProperty("spring.profiles.active", "dev");
        String nacosEnabled = environment.getProperty("spring.cloud.nacos.config.enabled", "true");

        if ("false".equalsIgnoreCase(nacosEnabled)) {
            log.info("[NacosExtraConfig] Nacos config disabled, skip loading extra configs");
            return;
        }

        String serverAddr = environment.getProperty("spring.cloud.nacos.config.server-addr",
                environment.getProperty("spring.cloud.nacos.server-addr", ""));
        if (StringUtils.isBlank(serverAddr)) {
            log.warn("[NacosExtraConfig] Nacos server-addr not configured, skip loading extra configs");
            return;
        }

        String namespace = environment.getProperty("spring.cloud.nacos.config.namespace",
                activeProfile);
        String group = environment.getProperty("spring.cloud.nacos.config.group", "DEFAULT_GROUP");

        // 构建配置属性
        CustomerNacosConfigProperties properties = new CustomerNacosConfigProperties();
        properties.setServerAddr(serverAddr);
        properties.setNamespace(namespace);
        properties.setGroup(group);
        try {
            properties.setEnv(EnvironmentEnum.valueOf(activeProfile));
        } catch (IllegalArgumentException e) {
            log.warn("[NacosExtraConfig] Unknown profile '{}', skip loading extra configs", activeProfile);
            return;
        }

        // 初始化环境配置
        properties.envConfigInit();

        // 创建 Loader 并加载
        NacosExtraConfigLoader loader = new NacosExtraConfigLoader(properties, null);
        try {
            org.springframework.core.env.CompositePropertySource composite = loader.loadExtraConfigs(environment);
            if (composite != null && composite.getPropertySources().iterator().hasNext()) {
                environment.getPropertySources().addAfter("applicationConfig", composite);
                log.info("[NacosExtraConfig] Extra configs added to environment for profile: {}", activeProfile);
            }
        } catch (Exception e) {
            log.warn("[NacosExtraConfig] Failed to load extra configs: {}", e.getMessage());
        }
    }
}
