package io.adana.infinite.system.domain.service;

/**
 * 密码加密服务接口
 *
 * <p>定义密码加密和验证的抽象，具体实现可以是BCrypt、Argon2等算法
 *
 * @author stanley
 */
public interface PasswordEncryptionService {

    /**
     * 加密明文密码
     *
     * @param plainPassword 明文密码
     * @return 加密后的密码哈希值
     */
    String encrypt(String plainPassword);

    /**
     * 验证明文密码是否与加密后的密码匹配
     *
     * @param plainPassword 明文密码
     * @param hashedPassword 加密后的密码哈希值
     * @return 是否匹配
     */
    boolean matches(String plainPassword, String hashedPassword);
}
