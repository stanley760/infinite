package io.adana.infinite.framework.nacos.config;

import io.adana.infinite.framework.common.config.InfiniteEncryptProperties;
import io.adana.infinite.framework.common.utils.encrypted.JasyptUtil;
import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.framework.nacos.enums.EnvironmentEnum;
import java.security.Security;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.*;

/**
 * 自动加载 Nacos 共享/扩展配置的监听器。
 *
 * <p>监听 {@link ApplicationEnvironmentPreparedEvent}，此时所有配置文件 （包括 profile-specific 的
 * application-dev.yml）和 spring.config.import 均已加载完毕，可以正常读取 Nacos 地址等信息。
 *
 * <p>自动加载 {@link EnvironmentEnum} 中定义的 {@code infinite-common.yml} 和 {@code
 * infinite-microservice.yaml}，无需在每个微服务的 spring.config.import 中手动声明。
 *
 * <p><b>为什么用 ApplicationListener 而不是 EnvironmentPostProcessor</b>： EnvironmentPostProcessor 执行时
 * application-dev.yml 尚未加载，读不到 Nacos 地址； ApplicationEnvironmentPreparedEvent 在所有配置文件加载后触发，正好满足需求。
 *
 * @author stanley
 */
@Slf4j
public class NacosExtraConfigEnvironmentPreparedEvent
        implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    private static final String ENCRYPT_PASSWORD_KEY = "infinite.encrypt.password";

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
            log.warn(
                    "[NacosExtraConfig] Nacos server-addr not configured, skip loading extra configs");
            return;
        }
        String username =
                environment.getProperty(
                        "spring.cloud.nacos.config.username",
                        environment.getProperty("spring.cloud.nacos.username"));
        String password =
                environment.getProperty(
                        "spring.cloud.nacos.config.password",
                        environment.getProperty("spring.cloud.nacos.password"));
        String contextPath =
                environment.getProperty(
                        "spring.cloud.nacos.config.context-path",
                        environment.getProperty("spring.cloud.nacos.context-path"));
        String namespace = environment.getProperty("spring.cloud.nacos.config.namespace");
        String group = environment.getProperty("spring.cloud.nacos.config.group", "DEFAULT_GROUP");

        log.info(
                "[NacosExtraConfig] Resolved Nacos connection: serverAddr={}, namespace={}, username={}, contextPath={}",
                serverAddr,
                namespace,
                username,
                contextPath);

        // 4. 解析环境枚举
        EnvironmentEnum envEnum;
        try {
            envEnum = EnvironmentEnum.valueOf(activeProfile);
        } catch (IllegalArgumentException e) {
            log.warn(
                    "[NacosExtraConfig] Unknown profile '{}', skip loading extra configs",
                    activeProfile);
            return;
        }

        // 5. 构建配置属性
        CustomerNacosConfigProperties properties = new CustomerNacosConfigProperties();
        properties.setServerAddr(serverAddr);
        properties.setNamespace(namespace);
        properties.setContextPath(contextPath);
        properties.setUsername(username);
        properties.setPassword(password);
        properties.setGroup(group);
        properties.setEnv(envEnum);
        properties.envConfigInit();

        // 6. 加载配置
        NacosExtraConfigLoader loader = new NacosExtraConfigLoader(properties, null);
        try {
            CompositePropertySource composite = loader.loadExtraConfigs();
            if (composite != null && composite.getPropertySources().iterator().hasNext()) {
                addPropertySourceToEnvironment(environment, composite);
                log.info(
                        "[NacosExtraConfig] Extra configs added to environment for profile: {}",
                        activeProfile);
            }
        } catch (Exception e) {
            log.warn("[NacosExtraConfig] Failed to load extra configs: {}", e.getMessage());
        }
    }

    /**
     * 获取加密密钥，优先级与 {@code InfiniteEncryptProperties} 一致。
     *
     * <p>优先级：JDK 安全属性 → 环境变量 → 配置属性（infinite.encrypt.password → jasypt.encryptor.password）
     */
    private String resolveEncryptPassword(ConfigurableEnvironment environment) {
        // 1. JDK 安全属性（最高优先级）
        try {
            String jdkPassword = Security.getProperty(ENCRYPT_PASSWORD_KEY);
            if (jdkPassword != null && !jdkPassword.isBlank()) {
                return jdkPassword;
            }
        } catch (Exception ignored) {
            // ignore
        }

        // 2. 环境变量
        String envPassword = System.getenv("INFINITE_ENCRYPT_PASSWORD");
        if (envPassword != null && !envPassword.isBlank()) {
            return envPassword;
        }

        // 3. 配置属性
        String password = environment.getProperty(ENCRYPT_PASSWORD_KEY);
        if (password != null && !password.isBlank()) {
            return password;
        }

        return environment.getProperty("jasypt.encryptor.password");
    }

    /**
     * 将额外配置的 PropertySource 添加到 Environment 中合适的位置。
     *
     * <p>Spring Boot 2.x bootstrap 上下文中 PropertySource 名称为 "applicationConfig"； Spring Boot 3.x
     * spring.config.import 机制下名称不同（如 "nacos:dataId"）。 按优先级从高到低尝试查找锚点，找到后插入其后；全部找不到则兜底添加。
     */
    private void addPropertySourceToEnvironment(
            ConfigurableEnvironment environment, CompositePropertySource composite) {
        // 解密 CompositePropertySource 中的所有 ENC() 密文，生成一个扁平化的 MapPropertySource
        PropertySource<?> decryptedSource = decryptCompositePropertySource(composite, environment);

        // 使用解密后的 PropertySource（如果有密文被解密），否则使用原始 composite
        PropertySource<?> sourceToAdd = decryptedSource != null ? decryptedSource : composite;

        // 打印当前所有 PropertySource 名称，便于排查
        log.info(
                "[NacosExtraConfig] Current PropertySource names: {}",
                environment.getPropertySources().stream()
                        .map(org.springframework.core.env.PropertySource::getName)
                        .toList());

        // 按优先级从高到低尝试锚点名称
        for (String anchor : findAnchors(environment)) {
            if (environment.getPropertySources().contains(anchor)) {
                environment.getPropertySources().addAfter(anchor, sourceToAdd);
                log.info("[NacosExtraConfig] Added extra configs after PropertySource: {}", anchor);
                return;
            }
        }
        // 兜底：添加到最后（优先级最低，但保证存在）
        environment.getPropertySources().addLast(sourceToAdd);
        log.info("[NacosExtraConfig] Added extra configs at last position (fallback)");
    }

    /** 生成候选锚点列表：先尝试已知名称，再动态查找 nacos 相关 PropertySource。 */
    private List<String> findAnchors(ConfigurableEnvironment environment) {
        List<String> anchors = new ArrayList<>();
        // 1. Spring Boot 2.x bootstrap 上下文名称
        anchors.add("applicationConfig");
        // 2. 动态查找包含 "nacos" 的 PropertySource（Spring Boot 3.x spring.config.import）
        for (org.springframework.core.env.PropertySource<?> ps : environment.getPropertySources()) {
            String name = ps.getName();
            if (name.toLowerCase().contains("nacos")) {
                anchors.add(name);
            }
        }
        // 3. 兜底锚点
        anchors.add("systemProperties");
        return anchors;
    }

    /**
     * 解密 CompositePropertySource 中所有 {@code ENC()} 密文，生成一个扁平化的 {@link MapPropertySource}。
     *
     * <p>遍历 CompositePropertySource 中的每个子 PropertySource，对其中的 {@code ENC(...)} 值解密为明文， 合并到一个扁平的 Map
     * 中，返回新的 MapPropertySource。这样后续所有从 Environment 读取的组件 （包括 jasypt 尚未包装的早期阶段）拿到的都是明文。
     *
     * <p>如果没有 ENC() 值需要解密，返回 {@code null}，调用方直接使用原始 composite。
     *
     * @param composite 包含额外配置的 CompositePropertySource
     * @param environment 用于获取加密密钥
     * @return 解密后的扁平化 MapPropertySource，如果没有密文则返回 null
     */
    private PropertySource<?> decryptCompositePropertySource(
            CompositePropertySource composite, ConfigurableEnvironment environment) {
        String encryptPassword = resolveEncryptPassword(environment);
        InfiniteEncryptProperties defaults = new InfiniteEncryptProperties();
        String algorithm = environment.getProperty("infinite.encrypt.algorithm");
        algorithm = StringUtils.isBlank(algorithm) ? defaults.getAlgorithm() : algorithm;

        String iterationsStr = environment.getProperty("infinite.encrypt.key-obtention-iterations");
        int iterations =
                StringUtils.isBlank(iterationsStr)
                        ? defaults.getKeyObtentionIterations()
                        : Integer.parseInt(iterationsStr);
        String prefix = environment.getProperty("infinite.encrypt.prefix");
        prefix = StringUtils.isBlank(prefix) ? defaults.getPrefix() : prefix;

        String suffix = environment.getProperty("infinite.encrypt.suffix");
        suffix = StringUtils.isBlank(suffix) ? defaults.getSuffix() : suffix;

        if (encryptPassword == null || encryptPassword.isBlank()) {
            log.debug(
                    "[NacosExtraConfig] No encrypt password found, skip ENC() decryption in extra configs");
            return null;
        }

        Map<String, Object> allDecrypted = new LinkedHashMap<>();
        boolean hasAnyEncrypted = false;

        for (PropertySource<?> ps : composite.getPropertySources()) {
            if (!(ps instanceof EnumerablePropertySource<?> eps)) {
                continue;
            }

            for (String name : eps.getPropertyNames()) {
                Object value = eps.getProperty(name);
                if (value instanceof String str && JasyptUtil.isEncrypted(str, prefix, suffix)) {
                    String cipherText = JasyptUtil.extractCipherText(str, prefix, suffix);
                    try {
                        String plainText =
                                JasyptUtil.decrypt(
                                        cipherText, encryptPassword, algorithm, iterations);
                        allDecrypted.put(name, plainText);
                        hasAnyEncrypted = true;
                        log.debug("[NacosExtraConfig] Decrypted ENC() property: {}", name);
                    } catch (Exception e) {
                        log.warn(
                                "[NacosExtraConfig] Failed to decrypt property {}: {}",
                                name,
                                e.getMessage());
                        allDecrypted.put(name, value);
                    }
                } else {
                    allDecrypted.put(name, value);
                }
            }
        }

        if (hasAnyEncrypted) {
            log.info(
                    "[NacosExtraConfig] Decrypted {} ENC() values in extra configs",
                    allDecrypted.size());
            return new MapPropertySource(composite.getName() + "-decrypted", allDecrypted);
        }

        return null;
    }
}
