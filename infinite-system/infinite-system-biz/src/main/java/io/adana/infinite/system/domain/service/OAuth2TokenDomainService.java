package io.adana.infinite.system.domain.service;

import static io.adana.infinite.framework.common.exception.Asserts.isTrue;

import io.adana.infinite.system.domain.exception.OAuth2DomainException;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.model.aggregate.OAuth2Client;
import io.adana.infinite.system.domain.model.aggregate.OAuth2RefreshToken;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.OAuth2AccessTokenRepository;
import io.adana.infinite.system.domain.repository.OAuth2ClientRepository;
import io.adana.infinite.system.domain.repository.OAuth2RefreshTokenRepository;
import io.adana.infinite.system.domain.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * OAuth2 令牌领域服务
 *
 * <p>处理访问令牌与刷新令牌的跨聚根业务逻辑：令牌签发、校验、刷新、注销。 令牌为不透明 UUID 字符串，DB 为唯一存储源。
 *
 * <p>参考 yudao-cloud OAuth2TokenServiceImpl 业务模型： - createAccessToken：先签发刷新令牌，再签发访问令牌，TTL 来自客户端配置 -
 * checkAccessToken：查表 + 过期校验，失败抛 {@link OAuth2DomainException} - refreshAccessToken：校验刷新令牌、删除旧访问令牌、复用刷新令牌签发新访问令牌 -
 * removeAccessToken：级联删除访问令牌与其刷新令牌
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2TokenDomainService {

    /** LoginUser.info 中的昵称键，需与 {@code io.adana.infinite.security.LoginUser.INFO_KEY_NICKNAME} 保持一致 */
    private static final String INFO_KEY_NICKNAME = "nickname";

    /** LoginUser.info 中的部门ID键，需与 {@code io.adana.infinite.security.LoginUser.INFO_KEY_DEPT_ID} 保持一致 */
    private static final String INFO_KEY_DEPT_ID = "deptId";

    /** 默认租户编号（管理后台单租户场景） */
    private static final Long DEFAULT_TENANT_ID = 0L;

    private final OAuth2ClientRepository oAuth2ClientRepository;
    private final OAuth2AccessTokenRepository oAuth2AccessTokenRepository;
    private final OAuth2RefreshTokenRepository oAuth2RefreshTokenRepository;
    private final UserRepository userRepository;

    // ===== 签发 =====

    /**
     * 创建访问令牌
     *
     * @param userId 用户ID
     * @param userType 用户类型
     * @param clientId 客户端编号
     * @param scopes 授权范围
     * @return 访问令牌聚合根
     */
    public OAuth2AccessToken createAccessToken(
            Long userId, Integer userType, String clientId, List<String> scopes) {
        // 1. 校验客户端
        OAuth2Client client = validateClient(clientId);

        // 2. 构建用户信息
        Map<String, String> userInfo = buildUserInfo(userId);

        // 3. 创建并保存刷新令牌
        LocalDateTime now = LocalDateTime.now();
        OAuth2RefreshToken refreshToken =
                OAuth2RefreshToken.create(
                        generateToken(),
                        userId,
                        userType,
                        clientId,
                        scopes,
                        now.plusSeconds(client.getRefreshTokenValidity()),
                        DEFAULT_TENANT_ID);
        oAuth2RefreshTokenRepository.save(refreshToken);

        // 4. 创建并保存访问令牌
        OAuth2AccessToken accessToken =
                OAuth2AccessToken.create(
                        generateToken(),
                        refreshToken.getRefreshToken(),
                        userId,
                        userType,
                        userInfo,
                        clientId,
                        scopes,
                        now.plusSeconds(client.getAccessTokenValidity()),
                        DEFAULT_TENANT_ID);
        oAuth2AccessTokenRepository.save(accessToken);

        log.info(
                "[createAccessToken] userId={}, userType={}, clientId={}",
                userId,
                userType,
                clientId);
        return accessToken;
    }

    // ===== 校验 =====

    /**
     * 校验访问令牌（不存在或已过期抛异常）
     *
     * @param accessToken 访问令牌字符串
     * @return 访问令牌聚合根
     */
    public OAuth2AccessToken checkAccessToken(String accessToken) {
        OAuth2AccessToken token =
                oAuth2AccessTokenRepository
                        .findByAccessToken(accessToken)
                        .orElseThrow(
                                () ->
                                        new io.adana.infinite.framework.common.exception
                                                .ServerException(
                                                OAuth2DomainException.OAUTH2_ACCESS_TOKEN_NOT_EXISTS
                                                        .getMsg(),
                                                OAuth2DomainException
                                                        .OAUTH2_ACCESS_TOKEN_NOT_EXISTS
                                                        .getCode()));
        isTrue(!token.isExpired()).throwException(OAuth2DomainException.OAUTH2_ACCESS_TOKEN_EXPIRED);
        return token;
    }

    /**
     * 获取访问令牌（不抛异常，不存在返回 empty）
     *
     * @param accessToken 访问令牌字符串
     * @return 访问令牌聚合根
     */
    public Optional<OAuth2AccessToken> getAccessToken(String accessToken) {
        return oAuth2AccessTokenRepository.findByAccessToken(accessToken);
    }

    // ===== 刷新 =====

    /**
     * 刷新访问令牌
     *
     * <p>校验刷新令牌 → 删除旧访问令牌 → 复用刷新令牌签发新访问令牌（刷新令牌不轮换）
     *
     * @param refreshToken 刷新令牌字符串
     * @param clientId 客户端编号
     * @return 新的访问令牌聚合根
     */
    public OAuth2AccessToken refreshAccessToken(String refreshToken, String clientId) {
        // 1. 校验刷新令牌存在
        OAuth2RefreshToken token =
                oAuth2RefreshTokenRepository
                        .findByRefreshToken(refreshToken)
                        .orElseThrow(
                                () ->
                                        new io.adana.infinite.framework.common.exception
                                                .ServerException(
                                                OAuth2DomainException.OAUTH2_REFRESH_TOKEN_NOT_EXISTS
                                                        .getMsg(),
                                                OAuth2DomainException
                                                        .OAUTH2_REFRESH_TOKEN_NOT_EXISTS
                                                        .getCode()));

        // 2. 校验客户端
        OAuth2Client client = validateClient(clientId);

        // 3. 校验 clientId 匹配
        isTrue(clientId.equals(token.getClientId()))
                .throwException(OAuth2DomainException.OAUTH2_REFRESH_TOKEN_CLIENT_MISMATCH);

        // 4. 删除该刷新令牌下的所有旧访问令牌
        oAuth2AccessTokenRepository.deleteByRefreshToken(refreshToken);

        // 5. 刷新令牌已过期：删除并抛异常
        if (token.isExpired()) {
            oAuth2RefreshTokenRepository.deleteByRefreshToken(refreshToken);
            throw new io.adana.infinite.framework.common.exception.ServerException(
                    OAuth2DomainException.OAUTH2_REFRESH_TOKEN_EXPIRED.getMsg(),
                    OAuth2DomainException.OAUTH2_REFRESH_TOKEN_EXPIRED.getCode());
        }

        // 6. 复用刷新令牌签发新访问令牌
        Map<String, String> userInfo = buildUserInfo(token.getUserId());
        OAuth2AccessToken accessToken =
                OAuth2AccessToken.create(
                        generateToken(),
                        token.getRefreshToken(),
                        token.getUserId(),
                        token.getUserType(),
                        userInfo,
                        token.getClientId(),
                        token.getScopes(),
                        LocalDateTime.now().plusSeconds(client.getAccessTokenValidity()),
                        token.getTenantId());
        oAuth2AccessTokenRepository.save(accessToken);

        log.info(
                "[refreshAccessToken] userId={}, clientId={}",
                token.getUserId(),
                clientId);
        return accessToken;
    }

    // ===== 注销 =====

    /**
     * 根据访问令牌字符串注销（级联删除其刷新令牌）
     *
     * @param accessToken 访问令牌字符串
     * @return 被注销的访问令牌（不存在返回 null）
     */
    public OAuth2AccessToken removeAccessToken(String accessToken) {
        OAuth2AccessToken token =
                oAuth2AccessTokenRepository.findByAccessToken(accessToken).orElse(null);
        if (token == null) {
            return null;
        }
        oAuth2AccessTokenRepository.deleteByAccessToken(accessToken);
        oAuth2RefreshTokenRepository.deleteByRefreshToken(token.getRefreshToken());
        log.info("[removeAccessToken] userId={}", token.getUserId());
        return token;
    }

    /**
     * 根据用户注销其所有令牌（踢下线）
     *
     * @param userId 用户ID
     * @param userType 用户类型
     */
    public void removeAccessToken(Long userId, Integer userType) {
        oAuth2AccessTokenRepository.deleteByUserIdAndUserType(userId, userType);
        oAuth2RefreshTokenRepository.deleteByUserIdAndUserType(userId, userType);
        log.info("[removeAccessToken] userId={}, userType={}", userId, userType);
    }

    // ===== 私有方法 =====

    private OAuth2Client validateClient(String clientId) {
        OAuth2Client client =
                oAuth2ClientRepository
                        .findByClientId(clientId)
                        .orElseThrow(
                                () ->
                                        new io.adana.infinite.framework.common.exception
                                                .ServerException(
                                                OAuth2DomainException.OAUTH2_CLIENT_NOT_EXISTS
                                                        .getMsg(),
                                                OAuth2DomainException.OAUTH2_CLIENT_NOT_EXISTS
                                                        .getCode()));
        isTrue(client.isValid()).throwException(OAuth2DomainException.OAUTH2_CLIENT_DISABLED);
        return client;
    }

    /** 构建 LoginUser.info 所需的用户信息（nickname、deptId） */
    private Map<String, String> buildUserInfo(Long userId) {
        if (userId == null || userId <= 0) {
            return Map.of();
        }
        Optional<User> userOpt = userRepository.findById(new UserId(userId));
        if (userOpt.isEmpty()) {
            return Map.of();
        }
        User user = userOpt.get();
        Map<String, String> info = new HashMap<>(4);
        if (user.getNickname() != null) {
            info.put(INFO_KEY_NICKNAME, user.getNickname());
        }
        if (user.getDeptId() != null) {
            info.put(INFO_KEY_DEPT_ID, String.valueOf(user.getDeptId()));
        }
        return info;
    }

    /** 生成不透明令牌字符串（32位 UUID，无连字符） */
    private String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
