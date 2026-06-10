package io.adana.infinite.system.infrastructure.security;

import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * BCrypt密码加密服务实现
 * <p>
 * 使用Spring Security的BCryptPasswordEncoder进行密码加密
 * BCrypt是一种安全的密码哈希算法，自动包含salt
 * </p>
 * @author stanley
 */
@Service
public class BCryptPasswordEncryptionServiceImpl implements PasswordEncryptionService {

    /**
     * BCrypt编码器
     * strength参数为12，表示2^12次迭代，平衡安全性和性能
     */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

    /**
     * 加密明文密码
     *
     * @param plainPassword 明文密码
     * @return 加密后的密码哈希值
     */
    @Override
    public String encrypt(String plainPassword) {
        return encoder.encode(plainPassword);
    }

    /**
     * 验证明文密码是否与加密后的密码匹配
     *
     * @param plainPassword   明文密码
     * @param hashedPassword 加密后的密码哈希值
     * @return 是否匹配
     */
    @Override
    public boolean matches(String plainPassword, String hashedPassword) {
        return encoder.matches(plainPassword, hashedPassword);
    }
}
