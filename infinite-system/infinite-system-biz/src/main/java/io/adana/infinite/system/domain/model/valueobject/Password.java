package io.adana.infinite.system.domain.model.valueobject;

import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import lombok.Getter;

import java.util.Objects;

/**
 * 密码值对象
 * <p>
 * 密码安全规则：
 * - 使用BCrypt加密存储
 * - 最少6位字符
 * - 加密后的哈希值不可逆
 * </p>
 */
@Getter
public class Password {

    private final String hashedValue;
    private final transient PasswordEncryptionService encryptionService;

    /**
     * 创建新密码（加密）
     * <p>
     * 用于用户创建或修改密码时，将明文密码加密存储
     * </p>
     *
     * @param plainPassword       明文密码
     * @param encryptionService 密码加密服务
     */
    public Password(String plainPassword, PasswordEncryptionService encryptionService) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        if (plainPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
        this.encryptionService = encryptionService;
        this.hashedValue = encryptionService.encrypt(plainPassword);
    }

    /**
     * 从数据库加载已加密的密码
     * <p>
     * 用于从数据库恢复用户密码时使用，不进行加密操作
     * </p>
     *
     * @param hashedValue 已加密的密码哈希值
     */
    public Password(String hashedValue) {
        if (hashedValue == null || hashedValue.isEmpty()) {
            throw new IllegalArgumentException("Hashed password cannot be null or empty");
        }
        this.hashedValue = hashedValue;
        this.encryptionService = null;
    }

    /**
     * 验证密码是否匹配
     *
     * @param plainPassword       明文密码
     * @param encryptionService 密码加密服务
     * @return 是否匹配
     */
    public boolean matches(String plainPassword, PasswordEncryptionService encryptionService) {
        return encryptionService.matches(plainPassword, this.hashedValue);
    }

    /**
     * 修改密码
     *
     * @param newPassword         新密码
     * @param encryptionService 密码加密服务
     * @return 新的密码值对象
     */
    public Password changePassword(String newPassword, PasswordEncryptionService encryptionService) {
        return new Password(newPassword, encryptionService);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Password password = (Password) o;
        return Objects.equals(hashedValue, password.hashedValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hashedValue);
    }

    @Override
    public String toString() {
        // 保护隐私，不输出实际值
        return "Password{hashedValue='***'}";
    }
}
