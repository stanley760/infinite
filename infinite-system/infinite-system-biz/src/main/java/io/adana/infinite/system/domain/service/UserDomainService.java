package io.adana.infinite.system.domain.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.Password;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.model.valueobject.Username;
import io.adana.infinite.system.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户领域服务
 *
 * <p>处理跨聚合根的业务逻辑或需要协调多个领域对象的业务操作
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDomainService {

    private final UserRepository userRepository;
    private final PasswordEncryptionService passwordEncryptionService;

    /**
     * 验证用户名唯一性
     *
     * @param username 用户名
     * @throws Exception 如果用户名已存在
     */
    public void validateUsernameUnique(Username username) {

        Asserts.isFalse(userRepository.existsByUsername(username.getValue()), username.getValue())
                .throwException(UserDomainException.USER_NAME_SAME_ERROR);
    }

    /**
     * 验证用户名唯一性（排除指定用户）
     *
     * @param username 用户名
     * @param excludeUserId 排除的用户ID
     * @throws Exception 如果用户名已存在
     */
    public void validateUsernameUnique(Username username, UserId excludeUserId) {

        Asserts.isFalse(
                        userRepository.existsByUsernameAndIdNot(
                                username.getValue(), excludeUserId.getValue()),
                        username.getValue())
                .throwException(UserDomainException.USER_NAME_SAME_ERROR);
    }

    /**
     * 创建用户（包含业务规则验证）
     *
     * @param userId 用户ID
     * @param userNo 用户编号
     * @param username 用户名
     * @param plainPassword 明文密码
     * @param nickName 昵称
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 用户聚合根
     */
    public User createUser(
            UserId userId,
            String userNo,
            Username username,
            String plainPassword,
            String nickName,
            Long creatorId,
            String creatorName) {
        // 验证用户名唯一性
        validateUsernameUnique(username);

        // 创建密码值对象
        Password password = new Password(plainPassword, passwordEncryptionService);

        // 创建用户聚合根
        return User.create(userId, userNo, username, password, nickName, creatorId, creatorName);
    }

    /**
     * 检查用户是否存在
     *
     * @param userId 用户ID
     * @return 是否存在
     */
    public boolean existsUser(UserId userId) {
        return userRepository.findById(userId).isPresent();
    }
}
