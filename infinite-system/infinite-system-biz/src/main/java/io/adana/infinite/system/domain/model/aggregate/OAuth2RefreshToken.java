package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.system.domain.model.valueobject.OAuth2RefreshTokenId;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;

/**
 * OAuth2 刷新令牌聚合根
 *
 * <p>刷新令牌为不透明 UUID 字符串，DB 存储，是 JWT 化后唯一的落库令牌（吊销锚点）。
 *
 * <p>每次刷新执行 rotation（轮换）：旧令牌标记 {@code rotated=true} 保留用于重用检测， 同时签发同族 （{@code
 * familyId}）的新刷新令牌。检测到已轮换令牌被再次使用时，判定令牌族泄露， 全族吊销 + 用户 ver+1。
 *
 * @author stanley
 */
@Getter
public class OAuth2RefreshToken extends AggregateRoot {

    // ===== 标识 =====
    private OAuth2RefreshTokenId refreshTokenId;

    // ===== 令牌字符串 =====
    private final String refreshToken;

    // ===== 用户信息 =====
    private final Long userId;
    private final Integer userType;
    private final String clientId;
    private final List<String> scopes;

    // ===== 过期与租户 =====
    private final LocalDateTime expiresTime;
    private Long tenantId;

    // ===== rotation（轮换与重用检测） =====

    /** 令牌族 ID（同一登录会话历次轮换的令牌共享同一 familyId） */
    private final String familyId;

    /** 是否已轮换（已被刷新使用过；再次出现即判定泄露） */
    private boolean rotated;

    private OAuth2RefreshToken(
            String refreshToken,
            Long userId,
            Integer userType,
            String clientId,
            List<String> scopes,
            LocalDateTime expiresTime,
            Long tenantId,
            String familyId,
            boolean rotated) {
        super();
        this.refreshToken = refreshToken;
        this.userId = userId;
        this.userType = userType;
        this.clientId = clientId;
        this.scopes = scopes;
        this.expiresTime = expiresTime;
        this.tenantId = tenantId;
        this.familyId = familyId;
        this.rotated = rotated;
    }

    /** 创建刷新令牌（新令牌族的首个令牌，rotated=false） */
    public static OAuth2RefreshToken create(
            String refreshToken,
            Long userId,
            Integer userType,
            String clientId,
            List<String> scopes,
            LocalDateTime expiresTime,
            Long tenantId,
            String familyId) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new IllegalArgumentException("refreshToken cannot be null or empty");
        }
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("userId must be a positive number");
        }
        if (familyId == null || familyId.isEmpty()) {
            throw new IllegalArgumentException("familyId cannot be null or empty");
        }
        return new OAuth2RefreshToken(
                refreshToken,
                userId,
                userType,
                clientId,
                scopes,
                expiresTime,
                tenantId,
                familyId,
                false);
    }

    /** 回填令牌ID（持久化层 insert 后调用） */
    public void assignId(OAuth2RefreshTokenId refreshTokenId) {
        if (this.refreshTokenId != null) {
            throw new IllegalStateException("RefreshTokenId already assigned");
        }
        this.refreshTokenId = refreshTokenId;
    }

    /** 令牌是否已过期 */
    public boolean isExpired() {
        return expiresTime == null || expiresTime.isBefore(LocalDateTime.now());
    }

    /** 是否已被轮换（重用检测判定依据） */
    public boolean isRotated() {
        return rotated;
    }

    /** 标记为已轮换（rotation 时持久化） */
    public void markRotated() {
        this.rotated = true;
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public OAuth2RefreshToken setTenantId(Long tenantId) {
        this.tenantId = tenantId;
        return this;
    }

    public OAuth2RefreshToken setRotated(boolean rotated) {
        this.rotated = rotated;
        return this;
    }
}
