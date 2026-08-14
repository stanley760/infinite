package io.adana.infinite.framework.common.config;

import java.security.Security;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Infinite 配置加密属性。
 *
 * <p>通过 {@code infinite.encrypt.*} 前缀配置加密相关参数。密钥获取优先级：
 *
 * <ol>
 *   <li>JDK 安全属性 {@code infinite.encrypt.password}（在 {@code $JAVA_HOME/conf/security/java.security}
 *       中配置）
 *   <li>环境变量 {@code INFINITE_ENCRYPT_PASSWORD}
 *   <li>配置文件 {@code infinite.encrypt.password} 或 JVM 参数 {@code -Dinfinite.encrypt.password=xxx}
 * </ol>
 *
 * @author sakura
 */
@Slf4j
@Data
@ConfigurationProperties(prefix = "infinite.encrypt")
public class InfiniteEncryptProperties {

    /** JDK 安全属性和环境变量中使用的密钥属性名。 */
    private static final String PASSWORD_PROPERTY_KEY = "infinite.encrypt.password";

    /** 加密密钥。优先从 JDK 安全属性或环境变量读取。 */
    private String password;

    /** PBKDF2 迭代次数，默认 1000（兼容旧密文），建议生产环境设为 600000 */
    private int keyObtentionIterations = 600000;

    /** 加密算法，默认 PBEWITHHMACSHA512ANDAES_256。 */
    private String algorithm = "PBEWITHHMACSHA512ANDAES_256";

    /** 密文前缀标识，默认 ENC( */
    private String prefix = "ENC(";

    /** 密文后缀标识，默认 ) */
    private String suffix = ")";

    /**
     * 获取加密密钥，按优先级从多个来源读取。
     *
     * <p>优先级：JDK 安全属性 → 环境变量 → 配置文件 / JVM 参数
     *
     * @return 加密密钥
     */
    public String getEffectivePassword() {
        // 1. JDK 安全属性（最高优先级，配置在 $JAVA_HOME/conf/security/java.security）
        String jdkPassword = resolveFromJdk();
        if (jdkPassword != null && !jdkPassword.isBlank()) {
            log.debug("[InfiniteEncrypt] Password resolved from JDK security property.");
            return jdkPassword;
        }

        // 2. 环境变量
        String envPassword = System.getenv("INFINITE_ENCRYPT_PASSWORD");
        if (envPassword != null && !envPassword.isBlank()) {
            log.debug("[InfiniteEncrypt] Password resolved from environment variable.");
            return envPassword;
        }

        // 3. 配置文件 / JVM 参数
        return password;
    }

    /**
     * 从 JDK 安全属性中读取密钥。
     *
     * <p>在 {@code $JAVA_HOME/conf/security/java.security} 文件中添加： {@code
     * infinite.encrypt.password=your-secret-key}
     *
     * @return 密钥值，未配置时返回 null
     */
    private String resolveFromJdk() {
        try {
            return Security.getProperty(PASSWORD_PROPERTY_KEY);
        } catch (Exception e) {
            log.warn(
                    "[InfiniteEncrypt] Failed to read JDK security property '{}': {}",
                    PASSWORD_PROPERTY_KEY,
                    e.getMessage());
            return null;
        }
    }
}
