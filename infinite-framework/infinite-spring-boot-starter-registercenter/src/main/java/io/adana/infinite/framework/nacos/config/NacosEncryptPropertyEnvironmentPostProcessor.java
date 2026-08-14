package io.adana.infinite.framework.nacos.config;

import io.adana.infinite.framework.common.config.InfiniteEncryptProperties;
import io.adana.infinite.framework.common.utils.PropertiesUtil;
import io.adana.infinite.framework.common.utils.encrypted.JasyptUtil;
import java.io.IOException;
import java.security.Security;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

/**
 * 在 Spring Boot 启动早期，将本地配置文件中 Nacos 相关的 ENC() 密文解密为明文。
 *
 * <p>执行时机：在 {@code ConfigDataEnvironmentPostProcessor}（处理 spring.config.import）之前，这样
 * spring-cloud-alibaba 的 {@code NacosConfigDataLoader} 创建 ConfigService 时，从 Environment 绑定到的就是明文。
 *
 * <p><b>为什么不能从 {@code environment.getProperty()} 读取</b>：{@code EnvironmentPostProcessor} 执行时，
 * {@code application-dev.yml} 尚未被 {@code ConfigDataEnvironmentPostProcessor} 加载到 Environment 中，所以
 * {@code environment.getProperty("spring.cloud.nacos.username")} 读不到值。因此本处理器自行使用 {@link
 * YamlPropertySourceLoader} 手动加载 classpath 上的 YAML 文件，从中提取 ENC() 密文并解密。
 *
 * <p>解密后的值通过 {@link MapPropertySource} 注入到 Environment 头部（最高优先级），确保后续所有读取者
 * （spring.config.import、spring-cloud-alibaba、nacos-client 的 HttpLoginProcessor）拿到的都是明文。
 *
 * @author sakura
 * @see NacosExtraConfigEnvironmentPreparedEvent
 */
@Slf4j
public class NacosEncryptPropertyEnvironmentPostProcessor
        implements EnvironmentPostProcessor, Ordered {

    /** 需要检查并解密的 Nacos 属性 key 列表 */
    private static final String[] NACOS_ENCRYPT_KEYS = {
        "spring.cloud.nacos.username",
        "spring.cloud.nacos.password",
        "spring.cloud.nacos.config.username",
        "spring.cloud.nacos.config.password",
        "spring.cloud.nacos.discovery.username",
        "spring.cloud.nacos.discovery.password",
    };

    /** 解密后写入的 PropertySource 名称 */
    private static final String DECRYPTED_PROPERTY_SOURCE_NAME =
            "nacosEncryptedPropertiesDecrypted";

    /**
     * 必须在 {@code ConfigDataEnvironmentPostProcessor} 之前执行。
     *
     * <p>{@code ConfigDataEnvironmentPostProcessor.ORDER = Integer.MIN_VALUE + 10}，因此我们使用 {@code
     * Integer.MIN_VALUE + 1}，确保在 spring.config.import 处理之前完成解密。
     */
    private static final int ORDER = Integer.MIN_VALUE + 1;

    /** 加密密钥配置属性 key */
    private static final String ENCRYPT_PASSWORD_KEY = "infinite.encrypt.password";

    private final YamlPropertySourceLoader yamlLoader = new YamlPropertySourceLoader();

    @Override
    public int getOrder() {
        return ORDER;
    }

    @Override
    public void postProcessEnvironment(
            ConfigurableEnvironment environment, SpringApplication application) {
        // 1. 获取加密密钥
        String encryptPassword = resolveEncryptPassword(environment);
        if (encryptPassword == null || encryptPassword.isBlank()) {
            log.debug("[NacosEncryptDecrypt] No encrypt password found, skip ENC() decryption");
            return;
        }

        // 2. 获取 ResourceLoader（优先用 SpringApplication 的，兜底用默认的）
        ResourceLoader resourceLoader =
                application != null && application.getResourceLoader() != null
                        ? application.getResourceLoader()
                        : new DefaultResourceLoader();

        // 3. 确定当前 profile
        String profile = determineActiveProfile(environment);

        // 4. 手动加载本地 YAML 文件，收集所有属性
        Map<String, Object> allProps = new LinkedHashMap<>();
        loadYamlProperties(resourceLoader, "application.yml", allProps);
        if (profile != null && !profile.isBlank()) {
            loadYamlProperties(resourceLoader, "application-" + profile + ".yml", allProps);
        }
        InfiniteEncryptProperties defaults = new InfiniteEncryptProperties();
        String algorithm =
                PropertiesUtil.getStringProperty(
                        allProps, "infinite.encrypt.algorithm", defaults.getAlgorithm());
        int iterations =
                PropertiesUtil.getIntProperty(
                        allProps,
                        "infinite.encrypt.key-obtention-iterations",
                        defaults.getKeyObtentionIterations());
        String prefix =
                PropertiesUtil.getStringProperty(
                        allProps, "infinite.encrypt.prefix", defaults.getPrefix());
        String suffix =
                PropertiesUtil.getStringProperty(
                        allProps, "infinite.encrypt.suffix", defaults.getSuffix());
        if (allProps.isEmpty()) {
            log.debug("[NacosEncryptDecrypt] No local YAML properties loaded, skip");
            return;
        }

        // 5. 筛选并解密 Nacos 相关的 ENC() 属性
        Map<String, Object> decryptedProperties = new LinkedHashMap<>();
        for (String key : NACOS_ENCRYPT_KEYS) {
            Object rawValue = allProps.get(key);
            if (rawValue instanceof String value && JasyptUtil.isEncrypted(value, prefix, suffix)) {
                String cipherText = JasyptUtil.extractCipherText(value, prefix, suffix);
                try {
                    String decrypted =
                            JasyptUtil.decrypt(cipherText, encryptPassword, algorithm, iterations);
                    decryptedProperties.put(key, decrypted);
                    log.info("[NacosEncryptDecrypt] Decrypted ENC() property: {}", key);
                } catch (Exception e) {
                    log.warn(
                            "[NacosEncryptDecrypt] Failed to decrypt property {}: {}",
                            key,
                            e.getMessage());
                }
            }
        }

        // 6. 将解密后的属性注入到 Environment 头部（最高优先级）
        if (!decryptedProperties.isEmpty()) {
            MapPropertySource decryptedSource =
                    new MapPropertySource(DECRYPTED_PROPERTY_SOURCE_NAME, decryptedProperties);

            if (environment.getPropertySources().contains(DECRYPTED_PROPERTY_SOURCE_NAME)) {
                environment.getPropertySources().remove(DECRYPTED_PROPERTY_SOURCE_NAME);
            }

            environment.getPropertySources().addFirst(decryptedSource);
            log.info(
                    "[NacosEncryptDecrypt] Decrypted {} Nacos properties and added to Environment",
                    decryptedProperties.size());
        }
    }

    /**
     * 使用 {@link YamlPropertySourceLoader} 加载 classpath 上的 YAML 文件，将属性展开后收集到 target Map 中。
     *
     * <p>YAML 文件中的层级结构会被 Spring Boot 展平为点分 key（如 {@code spring.cloud.nacos.username}）， 这与后续从
     * Environment 读取时的 key 格式一致。
     *
     * @param resourceLoader 资源加载器
     * @param filename 文件名（如 "application.yml"）
     * @param target 收集属性的 Map
     */
    private void loadYamlProperties(
            ResourceLoader resourceLoader, String filename, Map<String, Object> target) {
        Resource resource = resourceLoader.getResource("classpath:" + filename);
        if (!resource.exists()) {
            log.debug("[NacosEncryptDecrypt] YAML file not found: {}", filename);
            return;
        }

        try {
            List<PropertySource<?>> sources = yamlLoader.load(filename, resource);
            for (PropertySource<?> ps : sources) {
                if (ps instanceof EnumerablePropertySource<?> eps) {
                    for (String name : eps.getPropertyNames()) {
                        Object value = eps.getProperty(name);
                        if (value != null) {
                            target.put(name, value);
                        }
                    }
                }
            }
        } catch (IOException e) {
            log.warn(
                    "[NacosEncryptDecrypt] Failed to load YAML file {}: {}",
                    filename,
                    e.getMessage());
        }
    }

    /**
     * 确定当前激活的 profile。
     *
     * <p>优先从系统属性/环境变量读取 {@code spring.profiles.active}，因为此时 application.yml 尚未加载。 默认返回 "dev"。
     */
    private String determineActiveProfile(ConfigurableEnvironment environment) {
        // 优先从系统属性和环境变量获取
        String profile = System.getProperty("spring.profiles.active");
        if (profile != null && !profile.isBlank()) {
            return profile;
        }
        profile = System.getenv("SPRING_PROFILES_ACTIVE");
        if (profile != null && !profile.isBlank()) {
            return profile;
        }
        // 兜底从 Environment 获取（可能来自命令行参数等）
        profile = environment.getProperty("spring.profiles.active");
        if (profile != null && !profile.isBlank()) {
            return profile;
        }
        return "dev";
    }

    /**
     * 获取加密密钥，优先级与 {@code NacosExtraConfigEnvironmentPreparedEvent} 一致。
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
}
