package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.system.domain.model.valueobject.OAuth2RefreshTokenId;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;

/**
 * OAuth2 刷新令牌聚合根
 *
 * <p>刷新令牌为不透明 UUID 字符串，DB 存储，不缓存。 一个刷新令牌可对应多个访问令牌（刷新时旧访问令牌失效、签发新访问令牌，刷新令牌不变）。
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

    private OAuth2RefreshToken(
            String refreshToken,
            Long userId,
            Integer userType,
            String clientId,
            List<String> scopes,
            LocalDateTime expiresTime,
            Long tenantId) {
        super();
        this.refreshToken = refreshToken;
        this.userId = userId;
        this.userType = userType;
        this.clientId = clientId;
        this.scopes = scopes;
        this.expiresTime = expiresTime;
        this.tenantId = tenantId;
    }

    /** 创建刷新令牌 */
    public static OAuth2RefreshToken create(
            String refreshToken,
            Long userId,
            Integer userType,
            String clientId,
            List<String> scopes,
            LocalDateTime expiresTime,
            Long tenantId) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new IllegalArgumentException("refreshToken cannot be null or empty");
        }
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("userId must be a positive number");
        }
        return new OAuth2RefreshToken(
                refreshToken, userId, userType, clientId, scopes, expiresTime, tenantId);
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

    // ===== 从数据库恢复时使用的设置方法 =====

    public OAuth2RefreshToken setTenantId(Long tenantId) {
        this.tenantId = tenantId;
        return this;
    }
}
