package io.adana.infinite.system.application.command.auth;

import static io.adana.infinite.framework.common.exception.Asserts.isFalse;
import static io.adana.infinite.framework.common.exception.Asserts.isTrue;

import io.adana.infinite.framework.common.domain.enums.UserTypeEnum;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.AuthException;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.OAuth2TokenDomainService;
import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS 命令端 — 认证写操作
 *
 * <p>登录：用户名密码校验 → 状态校验 → 记录登录信息 → 签发访问令牌 注销：移除访问令牌（级联刷新令牌） 刷新：复用刷新令牌签发新访问令牌
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthCommandHandler {

    /** 管理后台登录固定使用的 OAuth2 客户端编号 */
    private static final String DEFAULT_CLIENT_ID = "default";

    private final UserRepository userRepository;
    private final PasswordEncryptionService passwordEncryptionService;
    private final OAuth2TokenDomainService oAuth2TokenDomainService;

    /**
     * 登录
     *
     * @param username 用户名
     * @param password 明文密码
     * @param loginIp 登录IP（可空）
     * @return 访问令牌聚合根
     */
    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleLogin(String username, String password, String loginIp) {
        // 1. 查找用户
        User user =
                userRepository
                        .findByUsername(username)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                AuthException.AUTH_LOGIN_BAD_CREDENTIALS.getMsg(),
                                                AuthException.AUTH_LOGIN_BAD_CREDENTIALS
                                                        .getCode()));

        // 2. 校验密码
        isTrue(user.getPassword().matches(password, passwordEncryptionService))
                .throwException(AuthException.AUTH_LOGIN_BAD_CREDENTIALS);

        // 3. 校验用户状态
        validateUserStatus(user);

        // 4. 记录登录信息
        if (loginIp != null) {
            user.recordLogin(loginIp);
            userRepository.save(user);
        }

        // 5. 签发访问令牌
        OAuth2AccessToken accessToken =
                oAuth2TokenDomainService.createAccessToken(
                        user.getUserId().getValue(),
                        UserTypeEnum.ADMIN.getValue(),
                        DEFAULT_CLIENT_ID,
                        null);

        log.info("[handleLogin] userId={}, username={}", user.getUserId().getValue(), username);
        return accessToken;
    }

    /** 注销（级联删除访问令牌与刷新令牌，需原子） */
    @Transactional(rollbackFor = Exception.class)
    public void handleLogout(String accessToken) {
        OAuth2AccessToken removed = oAuth2TokenDomainService.removeAccessToken(accessToken);
        if (removed != null) {
            log.info("[handleLogout] userId={}", removed.getUserId());
        }
    }

    /** 刷新令牌 */
    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleRefreshToken(String refreshToken) {
        return oAuth2TokenDomainService.refreshAccessToken(refreshToken, DEFAULT_CLIENT_ID);
    }

    private void validateUserStatus(User user) {
        Integer status = user.getStatus();
        if (UserStatusEnum.LOCKED.getCode() == (status != null ? status : -1)) {
            throw new ServerException(
                    AuthException.AUTH_LOGIN_USER_LOCKED.getMsg(),
                    AuthException.AUTH_LOGIN_USER_LOCKED.getCode());
        }
        isFalse(!user.isEnabled()).throwException(AuthException.AUTH_LOGIN_USER_DISABLED);
    }
}
