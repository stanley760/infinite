package io.adana.infinite.system.domain.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.Password;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户领域服务
 *
 * <p>处理跨聚合根的业务逻辑：用户名唯一性校验、用户创建（密码加密）
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDomainService {

    private final UserRepository userRepository;
    private final PasswordEncryptionService passwordEncryptionService;

    /**
     * 创建用户（包含业务规则验证 + 密码加密）
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param plainPassword 明文密码
     * @param nickname 昵称
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 用户聚合根
     */
    public User createUser(
            UserId userId,
            String username,
            String plainPassword,
            String nickname,
            Long creatorId,
            String creatorName) {
        // 验证用户名唯一性
        Asserts.isFalse(userRepository.existsByUsername(username), username)
                .throwException(UserDomainException.USER_NAME_SAME_ERROR);

        // 创建密码值对象
        Password password = new Password(plainPassword, passwordEncryptionService);

        // 创建用户聚合根
        return User.create(userId, username, password, nickname, creatorId, creatorName);
    }

    /**
     * 获取密码加密服务（供命令处理器使用）
     *
     * @return 密码加密服务
     */
    public PasswordEncryptionService getPasswordEncryptionService() {
        return passwordEncryptionService;
    }
}
