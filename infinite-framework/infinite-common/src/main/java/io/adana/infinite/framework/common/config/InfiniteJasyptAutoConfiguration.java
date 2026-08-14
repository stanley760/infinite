package io.adana.infinite.framework.common.config;

import io.adana.infinite.framework.common.utils.encrypted.JasyptUtil;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Infinite 配置加密自动装配。
 *
 * <p>基于 Jasypt 实现配置文件中敏感字段的加密/解密。在 yml 中使用 {@code ENC(密文)} 包裹密文，启动时自动解密。
 *
 * <p>密钥获取优先级：
 *
 * <ol>
 *   <li>环境变量 {@code INFINITE_ENCRYPT_PASSWORD}
 *   <li>配置属性 {@code infinite.encrypt.password}
 *   <li>JVM 参数 {@code -Dinfinite.encrypt.password=xxx}
 * </ol>
 *
 * <p>使用示例：
 *
 * <pre>{@code
 * # application.yml
 * spring:
 *   cloud:
 *     nacos:
 *       password: ENC(G6N718UuyPE5bHyWKyuLQSm02auQPUtm)
 * }</pre>
 *
 * @author sakura
 */
@Slf4j
@AutoConfiguration
@EnableConfigurationProperties(InfiniteEncryptProperties.class)
public class InfiniteJasyptAutoConfiguration {

    /** 自定义 Encryptor Bean 名称，Jasypt 默认查找名为 "jasyptStringEncryptor" 的 Bean。 */
    private static final String ENCRYPTOR_BEAN_NAME = "jasyptStringEncryptor";

    @Bean(ENCRYPTOR_BEAN_NAME)
    @ConditionalOnMissingBean(name = ENCRYPTOR_BEAN_NAME)
    public StringEncryptor stringEncryptor(InfiniteEncryptProperties properties) {
        String effectivePassword = resolvePassword(properties);

        String algorithm = properties.getAlgorithm();
        log.info(
                "[InfiniteEncrypt] Initializing encryptor with algorithm: {}, "
                        + "prefix: {}, suffix: {}",
                algorithm,
                properties.getPrefix(),
                properties.getSuffix());
        return JasyptUtil.createEncryptor(
                effectivePassword,
                properties.getAlgorithm(),
                properties.getKeyObtentionIterations(),
                2);
    }

    private String resolvePassword(InfiniteEncryptProperties properties) {
        String password = properties.getEffectivePassword();
        if (password == null || password.isBlank()) {
            log.warn(
                    "[InfiniteEncrypt] No encrypt password configured. "
                            + "Set environment variable INFINITE_ENCRYPT_PASSWORD "
                            + "or property infinite.encrypt.password.");
            return "";
        }
        return password;
    }
}
