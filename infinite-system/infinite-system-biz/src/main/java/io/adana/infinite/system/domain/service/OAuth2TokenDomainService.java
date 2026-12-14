package io.adana.infinite.system.domain.service;

import static io.adana.infinite.framework.common.exception.Asserts.isTrue;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenClaimsDTO;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenVerifier;
import io.adana.infinite.framework.common.utils.jwt.TokenVersionSnapshotDTO;
import io.adana.infinite.system.domain.exception.OAuth2DomainException;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.model.aggregate.OAuth2Client;
import io.adana.infinite.system.domain.model.aggregate.OAuth2RefreshToken;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.OAuth2ClientRepository;
import io.adana.infinite.system.domain.repository.OAuth2RefreshTokenRepository;
import io.adana.infinite.system.domain.repository.TokenVersionSnapshotRepository;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.infrastructure.security.JwtKeyManager;
import jakarta.annotation.PostConstruct;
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
 * OAuth2 令牌领域服务（JWT 本地验签架构）
 *
 * <p>签发（在线）：validateClient 不变 → RS256 私钥签发 JWT access token（无状态，不落库） + 不透明 UUID refresh
 * token（落库，吊销锚点）+ Redis 版本快照。
 *
 * <p>校验（离线）：本地验签 + ver 比对（user.token_version）。网关 / security-starter 各自本地验签 （JWKS + Redis
 * 快照），不远程调用；本方法为领域内省能力保留（如未来的 token introspection 端点）。
 *
 * <p>吊销：踢下线/登出/泄露 → user.token_version + 1（DB）+ 重写 Redis 快照 → 存量 JWT 即时失效。
 *
 * <p>刷新：rotation + 重用检测 —— 每次刷新轮换 refresh token（旧 token 标记 rotated）； 检测到已轮换 token
 * 被再次使用即判定泄露，删除整个令牌族 + ver+1。
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2TokenDomainService {

    /**
     * LoginUser.info 中的昵称键，需与 {@code io.adana.infinite.security.LoginUser.INFO_KEY_NICKNAME} 保持一致
     */
    private static final String INFO_KEY_NICKNAME = "nickname";

    /**
     * LoginUser.info 中的部门ID键，需与 {@code io.adana.infinite.security.LoginUser.INFO_KEY_DEPT_ID} 保持一致
     */
    private static final String INFO_KEY_DEPT_ID = "deptId";

    /** 默认租户编号（未开启租户功能、或请求未携带租户时） */
    private static final Long DEFAULT_TENANT_ID = 0L;

    private final OAuth2ClientRepository oAuth2ClientRepository;
    private final OAuth2RefreshTokenRepository oAuth2RefreshTokenRepository;
    private final UserRepository userRepository;
    private final TokenVersionSnapshotRepository tokenVersionSnapshotRepository;
    private final JwtKeyManager jwtKeyManager;

    /** system 自身验签器（公钥直接来自 JwtKeyManager，不走 JWKS HTTP），构造器注入完成后初始化 */
    private JwtTokenVerifier tokenVerifier;

    @PostConstruct
    void initTokenVerifier() {
        this.tokenVerifier = new JwtTokenVerifier(jwtKeyManager.getIssuer(), jwtKeyManager);
    }

    // ===== 签发 =====

    /**
     * 创建访问令牌
     *
     * @param userId 用户ID
     * @param userType 用户类型
     * @param clientId 客户端编号
     * @param scopes 授权范围
     * @return 访问令牌聚合根（accessToken = JWT，refreshToken = 不透明 UUID 已落库）
     */
    public OAuth2AccessToken createAccessToken(
            Long userId, Integer userType, String clientId, List<String> scopes) {
        // 1. 校验客户端（存在 + 启用，逻辑不变）
        OAuth2Client client = validateClient(clientId);

        // 2. 读取用户（ver 来源 + info 快照来源）
        User user = findUser(userId);

        // 3. 令牌绑定当前租户（登录请求由 tenant-id 请求头确定；未开启租户时为系统租户 0）
        Long tenantId = currentTenantId();

        // 4. 创建并保存刷新令牌（新令牌族首令牌）
        LocalDateTime now = LocalDateTime.now();
        OAuth2RefreshToken refreshToken =
                OAuth2RefreshToken.create(
                        generateToken(),
                        userId,
                        userType,
                        clientId,
                        scopes,
                        now.plusSeconds(client.getRefreshTokenValidity()),
                        tenantId,
                        generateToken());
        oAuth2RefreshTokenRepository.save(refreshToken);

        // 5. 签发 JWT 访问令牌（无状态，不落库）+ 写版本快照
        OAuth2AccessToken accessToken =
                issueAccessToken(
                        user,
                        userId,
                        userType,
                        client,
                        scopes,
                        refreshToken.getRefreshToken(),
                        tenantId,
                        now);

        log.info(
                "[createAccessToken] userId={}, userType={}, clientId={}",
                userId,
                userType,
                clientId);
        return accessToken;
    }

    // ===== 校验 =====

    /**
     * 校验访问令牌（本地验签 + ver 比对；无效/过期/已吊销抛异常）
     *
     * @param accessToken JWT 访问令牌
     * @return 访问令牌聚合根
     */
    public OAuth2AccessToken checkAccessToken(String accessToken) {
        // 1. 本地验签（RS256 / iss / exp / tid），失败不区分原因
        JwtTokenClaimsDTO claims = verifyAccessToken(accessToken);
        if (claims == null) {
            throw new ServerException(
                    OAuth2DomainException.OAUTH2_ACCESS_TOKEN_INVALID.getMsg(),
                    OAuth2DomainException.OAUTH2_ACCESS_TOKEN_INVALID.getCode());
        }

        // 2. ver 比对（DB 为准）：不等即已吊销
        User user = findUser(claims.getUserId());
        isTrue(
                        claims.getTokenVersion() != null
                                && claims.getTokenVersion().equals(currentTokenVersion(user)))
                .throwException(OAuth2DomainException.OAUTH2_ACCESS_TOKEN_REVOKED);

        // 3. 从 claims 还原聚合（refreshToken 不落库不可知，为 null）
        return OAuth2AccessToken.create(
                accessToken,
                null,
                claims.getUserId(),
                claims.getUserType(),
                buildUserInfo(user),
                claims.getClientId(),
                claims.getScopes(),
                claims.getExpiresTime(),
                claims.getTenantId());
    }

    // ===== 刷新 =====

    /**
     * 刷新访问令牌（rotation + 重用检测）
     *
     * <p>校验刷新令牌 → 重用检测（已轮换 token 再现即判泄露，全族吊销 + ver+1）→ 过期处理 → 轮换 （旧 token 标记 rotated，签发同族新 refresh
     * token）→ 签发新 JWT。
     *
     * @param refreshToken 刷新令牌字符串
     * @param clientId 客户端编号
     * @return 新的访问令牌聚合根（携带轮换后的新 refresh token）
     */
    public OAuth2AccessToken refreshAccessToken(String refreshToken, String clientId) {
        // 1. 校验刷新令牌存在
        OAuth2RefreshToken token =
                oAuth2RefreshTokenRepository
                        .findByRefreshToken(refreshToken)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                OAuth2DomainException
                                                        .OAUTH2_REFRESH_TOKEN_NOT_EXISTS
                                                        .getMsg(),
                                                OAuth2DomainException
                                                        .OAUTH2_REFRESH_TOKEN_NOT_EXISTS
                                                        .getCode()));

        // 2. 校验客户端
        OAuth2Client client = validateClient(clientId);

        // 3. 校验 clientId 匹配
        isTrue(clientId.equals(token.getClientId()))
                .throwException(OAuth2DomainException.OAUTH2_REFRESH_TOKEN_CLIENT_MISMATCH);

        // 4. 重用检测：已轮换的 refresh token 被再次使用 → 判定泄露，吊销整个令牌族
        if (token.isRotated()) {
            revokeTokenFamily(token);
            throw new ServerException(
                    OAuth2DomainException.OAUTH2_REFRESH_TOKEN_REUSED.getMsg(),
                    OAuth2DomainException.OAUTH2_REFRESH_TOKEN_REUSED.getCode());
        }

        // 5. 刷新令牌已过期：删除并抛异常
        if (token.isExpired()) {
            oAuth2RefreshTokenRepository.deleteByRefreshToken(refreshToken);
            throw new ServerException(
                    OAuth2DomainException.OAUTH2_REFRESH_TOKEN_EXPIRED.getMsg(),
                    OAuth2DomainException.OAUTH2_REFRESH_TOKEN_EXPIRED.getCode());
        }

        // 6. rotation：旧 token 标记已轮换（保留用于重用检测），签发同族新 refresh token
        LocalDateTime now = LocalDateTime.now();
        token.markRotated();
        oAuth2RefreshTokenRepository.save(token);
        OAuth2RefreshToken newRefreshToken =
                OAuth2RefreshToken.create(
                        generateToken(),
                        token.getUserId(),
                        token.getUserType(),
                        token.getClientId(),
                        token.getScopes(),
                        now.plusSeconds(client.getRefreshTokenValidity()),
                        token.getTenantId(),
                        token.getFamilyId());
        oAuth2RefreshTokenRepository.save(newRefreshToken);

        // 7. 签发新 JWT（ver 取用户当前值；租户沿用刷新令牌所属租户，不取当前请求的租户头）
        User user = findUser(token.getUserId());
        OAuth2AccessToken accessToken =
                issueAccessToken(
                        user,
                        token.getUserId(),
                        token.getUserType(),
                        client,
                        token.getScopes(),
                        newRefreshToken.getRefreshToken(),
                        token.getTenantId(),
                        now);

        log.info(
                "[refreshAccessToken] userId={}, clientId={}, familyId={}",
                token.getUserId(),
                clientId,
                token.getFamilyId());
        return accessToken;
    }

    // ===== 注销 =====

    /**
     * 根据访问令牌注销（登出）
     *
     * <p>access token 无库可删：删该用户全部刷新令牌（无法再续期）+ ver+1（存量 JWT 即时失效）。
     *
     * @param accessToken JWT 访问令牌
     * @return 被注销的访问令牌（验签失败返回 null）
     */
    public OAuth2AccessToken removeAccessToken(String accessToken) {
        JwtTokenClaimsDTO claims = verifyAccessToken(accessToken);
        if (claims == null) {
            return null;
        }
        revokeUserTokens(claims.getUserId(), claims.getUserType());
        log.info("[removeAccessToken] userId={}", claims.getUserId());
        return OAuth2AccessToken.create(
                accessToken,
                null,
                claims.getUserId(),
                claims.getUserType(),
                Map.of(),
                claims.getClientId(),
                claims.getScopes(),
                claims.getExpiresTime(),
                claims.getTenantId());
    }

    /**
     * 根据用户注销其所有令牌（踢下线）
     *
     * @param userId 用户ID
     * @param userType 用户类型
     */
    public void removeAccessToken(Long userId, Integer userType) {
        revokeUserTokens(userId, userType);
        log.info("[removeAccessToken] userId={}, userType={}", userId, userType);
    }

    // ===== 私有方法 =====

    /** 签发 JWT 访问令牌并写 Redis 版本快照 */
    private OAuth2AccessToken issueAccessToken(
            User user,
            Long userId,
            Integer userType,
            OAuth2Client client,
            List<String> scopes,
            String refreshToken,
            Long tenantId,
            LocalDateTime now) {
        long tokenVersion = currentTokenVersion(user);
        LocalDateTime expiresTime = now.plusSeconds(client.getAccessTokenValidity());

        JwtTokenClaimsDTO claims = new JwtTokenClaimsDTO();
        claims.setIssuer(jwtKeyManager.getIssuer());
        claims.setUserId(userId);
        claims.setUserType(userType);
        claims.setTenantId(tenantId);
        claims.setClientId(client.getClientId());
        claims.setScopes(scopes);
        claims.setTokenVersion(tokenVersion);
        claims.setJti(generateToken());
        claims.setExpiresTime(expiresTime);

        String jwt;
        try {
            jwt = jwtKeyManager.sign(claims);
        } catch (Exception e) {
            throw new ServerException(
                    OAuth2DomainException.OAUTH2_TOKEN_PARAM_ERROR.getMsg(),
                    OAuth2DomainException.OAUTH2_TOKEN_PARAM_ERROR.getCode());
        }

        // 版本快照（ver + info），校验方一次 GET 拿到吊销比对与 LoginUser.info
        writeSnapshot(user, userId, userType, tokenVersion);

        return OAuth2AccessToken.create(
                jwt,
                refreshToken,
                userId,
                userType,
                buildUserInfo(user),
                client.getClientId(),
                scopes,
                expiresTime,
                tenantId);
    }

    /** 吊销用户全部令牌：删刷新令牌 + ver+1（DB）+ 重写快照 */
    private void revokeUserTokens(Long userId, Integer userType) {
        oAuth2RefreshTokenRepository.deleteByUserIdAndUserType(userId, userType);
        bumpTokenVersion(userId, userType);
    }

    /** 吊销令牌族（泄露止损）：删全族刷新令牌 + ver+1 */
    private void revokeTokenFamily(OAuth2RefreshToken token) {
        oAuth2RefreshTokenRepository.deleteByFamilyId(token.getFamilyId());
        bumpTokenVersion(token.getUserId(), token.getUserType());
        log.warn(
                "[revokeTokenFamily] 检测到刷新令牌重用, userId={}, familyId={}",
                token.getUserId(),
                token.getFamilyId());
    }

    /** ver+1（DB）并同步重写 Redis 快照 */
    private void bumpTokenVersion(Long userId, Integer userType) {
        User user = findUser(userId);
        if (user == null) {
            log.warn("[bumpTokenVersion] 用户不存在, 跳过 ver+1, userId={}", userId);
            return;
        }
        user.bumpTokenVersion();
        userRepository.save(user);
        writeSnapshot(user, userId, userType, user.getTokenVersion());
    }

    /** 写 Redis 版本快照（写入失败不阻断主流程） */
    private void writeSnapshot(User user, Long userId, Integer userType, long tokenVersion) {
        TokenVersionSnapshotDTO snapshot = new TokenVersionSnapshotDTO();
        snapshot.setVer(tokenVersion);
        if (user != null) {
            snapshot.setNickname(user.getNickname());
            snapshot.setDeptId(user.getDeptId() == null ? null : String.valueOf(user.getDeptId()));
        }
        tokenVersionSnapshotRepository.save(userId, userType, snapshot);
    }

    /** 本地验签，失败返回 null（不区分原因，避免向调用方泄露细节） */
    private JwtTokenClaimsDTO verifyAccessToken(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            return null;
        }
        return tokenVerifier.verify(accessToken);
    }

    private OAuth2Client validateClient(String clientId) {
        OAuth2Client client =
                oAuth2ClientRepository
                        .findByClientId(clientId)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                OAuth2DomainException.OAUTH2_CLIENT_NOT_EXISTS
                                                        .getMsg(),
                                                OAuth2DomainException.OAUTH2_CLIENT_NOT_EXISTS
                                                        .getCode()));
        isTrue(client.isValid()).throwException(OAuth2DomainException.OAUTH2_CLIENT_DISABLED);
        return client;
    }

    private User findUser(Long userId) {
        if (userId == null || userId <= 0) {
            return null;
        }
        return userRepository.findById(new UserId(userId)).orElse(null);
    }

    /** 用户当前令牌版本（无用户记录视为 0） */
    private long currentTokenVersion(User user) {
        return user == null || user.getTokenVersion() == null ? 0L : user.getTokenVersion();
    }

    /** 构建 LoginUser.info 所需的用户信息（nickname、deptId） */
    private Map<String, String> buildUserInfo(User user) {
        if (user == null) {
            return Map.of();
        }
        Map<String, String> info = new HashMap<>(4);
        if (user.getNickname() != null) {
            info.put(INFO_KEY_NICKNAME, user.getNickname());
        }
        if (user.getDeptId() != null) {
            info.put(INFO_KEY_DEPT_ID, String.valueOf(user.getDeptId()));
        }
        return info;
    }

    /** 当前请求的租户编号：取自 tenant-id 请求头；未开启租户或请求未携带时回落到系统租户 0 */
    private Long currentTenantId() {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId != null ? tenantId : DEFAULT_TENANT_ID;
    }

    /**
     * 读取刷新令牌所属的租户（不消费令牌）
     *
     * @return 租户编号；刷新令牌不存在时为空
     */
    public Optional<Long> getRefreshTokenTenantId(String refreshToken) {
        return oAuth2RefreshTokenRepository
                .findByRefreshToken(refreshToken)
                .map(OAuth2RefreshToken::getTenantId);
    }

    /** 生成不透明令牌字符串（32位 UUID，无连字符；refreshToken / familyId / jti 复用） */
    private String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
