package io.adana.infinite.framework.common.utils.encrypted;

import java.security.Security;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;
import org.jasypt.iv.RandomIvGenerator;

/**
 * Jasypt 加密/解密工具类。
 *
 * <p>供开发人员生成密文使用。可在测试类或命令行中调用。
 *
 * <p>使用示例：
 *
 * <pre>{@code
 * // 加密
 * String encrypted = JasyptUtil.encrypt("my-password", "my-secret-key");
 * System.out.println("ENC(" + encrypted + ")");
 *
 * // 解密
 * String decrypted = JasyptUtil.decrypt(encrypted, "my-secret-key");
 * }</pre>
 *
 * @author sakura
 */
@Slf4j
public class JasyptUtil {

    private static final String DEFAULT_ALGORITHM = "PBEWITHHMACSHA512ANDAES_256";
    private static final String FALLBACK_ALGORITHM = "PBEWithMD5AndDES";

    private JasyptUtil() {}

    /**
     * 使用默认算法加密明文。
     *
     * @param plainText 明文
     * @param password 加密密钥
     * @return 密文（Base64 编码）
     */
    public static String encrypt(String plainText, String password, int iterations) {
        return encrypt(plainText, password, DEFAULT_ALGORITHM, iterations);
    }

    /**
     * 使用指定算法加密明文。
     *
     * @param plainText 明文
     * @param password 加密密钥
     * @param algorithm 加密算法
     * @return 密文（Base64 编码）
     */
    public static String encrypt(
            String plainText, String password, String algorithm, int iterations) {
        try {
            StringEncryptor encryptor = createEncryptor(password, algorithm, iterations);
            return encryptor.encrypt(plainText);
        } catch (Exception e) {
            if (DEFAULT_ALGORITHM.equals(algorithm)) {
                log.warn(
                        "[JasyptUtil] Algorithm {} not available, falling back to {}",
                        algorithm,
                        FALLBACK_ALGORITHM);
                return encrypt(plainText, password, FALLBACK_ALGORITHM, iterations);
            }
            throw new RuntimeException("Encryption failed: " + e.getMessage(), e);
        }
    }

    public static String decrypt(String cipherText, String password, int iterations) {
        return decrypt(cipherText, password, DEFAULT_ALGORITHM, iterations);
    }

    /**
     * 使用指定算法解密密文。
     *
     * @param cipherText 密文（Base64 编码）
     * @param password 加密密钥
     * @param algorithm 加密算法
     * @return 明文
     */
    public static String decrypt(
            String cipherText, String password, String algorithm, int iterations) {
        try {
            StringEncryptor encryptor = createEncryptor(password, algorithm, iterations);
            return encryptor.decrypt(cipherText);
        } catch (Exception e) {
            if (DEFAULT_ALGORITHM.equals(algorithm)) {
                log.warn(
                        "[JasyptUtil] Algorithm {} not available, falling back to {}",
                        algorithm,
                        FALLBACK_ALGORITHM);
                return decrypt(cipherText, password, FALLBACK_ALGORITHM, iterations);
            }
            throw new RuntimeException("Decryption failed: " + e.getMessage(), e);
        }
    }

    /**
     * 创建加密器实例。
     *
     * @param password 加密密钥
     * @param algorithm 加密算法
     * @return StringEncryptor 实例
     */
    public static StringEncryptor createEncryptor(
            String password, String algorithm, int iterations, int poolSize) {
        PooledPBEStringEncryptor encryptor = new PooledPBEStringEncryptor();
        SimpleStringPBEConfig config = new SimpleStringPBEConfig();
        config.setPassword(password);
        config.setAlgorithm(algorithm);
        config.setKeyObtentionIterations(String.valueOf(iterations));
        config.setPoolSize(String.valueOf(poolSize));
        config.setProviderName("SunJCE");
        config.setSaltGeneratorClassName("org.jasypt.salt.RandomSaltGenerator");
        config.setStringOutputType("base64");
        if (algorithm.contains("AES")) {
            config.setIvGeneratorClassName(RandomIvGenerator.class.getName());
        }
        encryptor.setConfig(config);
        return encryptor;
    }

    public static StringEncryptor createEncryptor(
            String password, String algorithm, int iterations) {
        return createEncryptor(password, algorithm, iterations, 1);
    }

    /**
     * 判断值是否为 ENC() 密文格式。
     *
     * @param value 属性值
     * @return 如果是 ENC(...) 格式返回 true
     */
    public static boolean isEncrypted(String value, String prefix, String suffix) {
        return value.startsWith(prefix) && value.endsWith(suffix);
    }

    /**
     * 从 ENC(...) 格式中提取密文部分。
     *
     * @param value ENC(...) 格式的值
     * @return 括号内的密文字符串
     */
    public static String extractCipherText(String value, String prefix, String suffix) {
        return value.substring(prefix.length(), value.length() - suffix.length());
    }

    /**
     * 命令行工具：生成加密密文。
     *
     * <p>用法：java -cp infinite-common.jar
     * io.adana.infinite.framework.common.utils.encrypted.JasyptUtil &lt;明文&gt; &lt;密钥&gt;
     *
     * @param args args[0] = 明文, args[1] = 密钥
     */
    public static void main(String[] args) {

        String plainText = "nacos";
        String password = Security.getProperty("infinite.encrypt.password");
        String encrypted = encrypt(plainText, password, 600000);
        System.out.println("Plain text: " + plainText);
        System.out.println("Encrypted:  " + encrypted);
        System.out.println("YAML usage: ENC(" + encrypted + ")");

        // 验证解密
        String encrypted1 =
                "bxTssV5YjSPrhuKbXBEEREfFHdOjGzfdam9HKe/rJeTBjmqgCgKyJ82eJBvh7+Rcd3OhM1HqvhifmYAP9LRUwiPmSIFNMH5PD8UUuHbBUfgNU5O83Yiz50cAy64nHVZF3YgfYTX3MPqTDvNyRk/OCwVW2djYBe5kVMsq94dbgf/JKOFK/0kPk+QaVwmu/Rrj";
        String decrypted = decrypt(encrypted1, password, 600000);
        System.out.println("Decrypted:  " + decrypted);
        System.out.println("Verify:     " + (plainText.equals(decrypted) ? "PASS" : "FAIL"));
    }
}
