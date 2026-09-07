package io.adana.infinite.system.domain.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.Password;
import io.adana.infinite.system.domain.repository.UserRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * 用户领域服务
 *
 * <p>处理跨聚合根的业务逻辑：用户唯一性校验、用户创建（密码加密）
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDomainService {

    private final UserRepository userRepository;

    /** 获取密码加密服务（供命令处理器使用） */
    @Getter private final PasswordEncryptionService passwordEncryptionService;

    /**
     * 创建用户（密码加密 + 创建聚合根）。
     *
     * <p>用户ID 由持久化层在 insert 时自动生成。
     *
     * <p>注意：唯一性校验已抽离至 {@link #validateUserUnique(Long, String, String, String)}，
     * 调用方需在创建前显式调用该方法，以便在统一作用域内关闭数据权限。
     *
     * @param username 用户名
     * @param plainPassword 明文密码
     * @param nickname 昵称
     * @return 用户聚合根
     */
    public User createUser(String username, String plainPassword, String nickname) {
        return createUser(username, plainPassword, nickname, null);
    }

    /**
     * 创建用户（含可选手机号）。
     *
     * @param username 用户名
     * @param plainPassword 明文密码
     * @param nickname 昵称
     * @param mobile 手机号（可选，唯一性由调用方经 {@link #validateUserUnique} 校验）
     * @return 用户聚合根
     */
    public User createUser(String username, String plainPassword, String nickname, String mobile) {
        // 创建密码值对象
        Password password = new Password(plainPassword, passwordEncryptionService);

        // 创建用户聚合根（ID 由持久化层自动生成）
        User user = User.create(username, password, nickname);
        if (StringUtils.isNotBlank(mobile)) {
            user.setMobile(mobile);
        }
        return user;
    }

    /**
     * 校验用户唯一性（用户名 / 手机号 / 邮箱）。
     *
     * <p>创建场景（{@code id == null}）：仅校验三项均不存在；更新场景（{@code id != null}）：校验三项不存在或属于自身。
     *
     * <p>调用方应使用 {@code DataPermissionUtils.executeIgnore} 包裹本方法，避免操作者仅有部分数据权限时
     * 查不到其他部门同名/同手机/同邮箱用户导致唯一性校验漏判。
     *
     * @param id 用户ID（创建时为 null）
     * @param username 用户名（blank 则跳过该项校验）
     * @param mobile 手机号（blank 则跳过该项校验）
     * @param email 邮箱（blank 则跳过该项校验）
     */
    public void validateUserUnique(Long id, String username, String mobile, String email) {
        // 校验用户名唯一
        if (StringUtils.isNotBlank(username)) {
            boolean exists =
                    id == null
                            ? userRepository.existsByUsername(username)
                            : userRepository.existsByUsernameAndIdNot(username, id);
            Asserts.isFalse(exists, username)
                    .throwException(UserDomainException.USER_NAME_SAME_ERROR);
        }
        // 校验手机号唯一
        if (StringUtils.isNotBlank(mobile)) {
            boolean exists =
                    id == null
                            ? userRepository.existsByMobile(mobile)
                            : userRepository.existsByMobileAndIdNot(mobile, id);
            Asserts.isFalse(exists, mobile).throwException(UserDomainException.USER_MOBILE_EXISTS);
        }
        // 校验邮箱唯一
        if (StringUtils.isNotBlank(email)) {
            boolean exists =
                    id == null
                            ? userRepository.existsByEmail(email)
                            : userRepository.existsByEmailAndIdNot(email, id);
            Asserts.isFalse(exists, email).throwException(UserDomainException.USER_EMAIL_EXISTS);
        }
    }
}
