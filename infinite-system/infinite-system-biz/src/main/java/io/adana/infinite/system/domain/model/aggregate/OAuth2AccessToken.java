package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.system.domain.model.valueobject.OAuth2AccessTokenId;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/**
 * OAuth2 访问令牌聚合根
 *
 * <p>令牌为不透明 UUID 字符串，校验时通过 {@code accessToken} 字符串查表。
 * 令牌与刷新令牌成对创建，刷新时复用同一刷新令牌、签发新的访问令牌。
 *
 * @author stanley
 */
@Getter
public class OAuth2AccessToken extends AggregateRoot {

    // ===== 标识 =====
    private OAuth2AccessTokenId accessTokenId;

    // ===== 令牌字符串 =====
    private final String accessToken;
    private final String refreshToken;

    // ===== 用户信息 =====
    private final Long userId;
    private final Integer userType;
    private final Map<String, String> userInfo;
    private final String clientId;
    private final List<String> scopes;

    // ===== 过期与租户 =====
    private final LocalDateTime expiresTime;
    private Long tenantId;

    private OAuth2AccessToken(
            String accessToken,
            String refreshToken,
            Long userId,
            Integer userType,
            Map<String, String> userInfo,
            String clientId,
            List<String> scopes,
            LocalDateTime expiresTime,
            Long tenantId) {
        super();
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.userId = userId;
        this.userType = userType;
        this.userInfo = userInfo;
        this.clientId = clientId;
        this.scopes = scopes;
        this.expiresTime = expiresTime;
        this.tenantId = tenantId;
    }

    /**
     * 创建访问令牌
     *
     * <p>令牌字符串与过期时间由领域服务生成（基于客户端 TTL），此处仅组装聚合状态。
     *
     * @return 访问令牌聚合根
     */
    public static OAuth2AccessToken create(
            String accessToken,
            String refreshToken,
            Long userId,
            Integer userType,
            Map<String, String> userInfo,
            String clientId,
            List<String> scopes,
            LocalDateTime expiresTime,
            Long tenantId) {
        if (accessToken == null || accessToken.isEmpty()) {
            throw new IllegalArgumentException("accessToken cannot be null or empty");
        }
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new IllegalArgumentException("refreshToken cannot be null or empty");
        }
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("userId must be a positive number");
        }
        return new OAuth2AccessToken(
                accessToken,
                refreshToken,
                userId,
                userType,
                userInfo,
                clientId,
                scopes,
                expiresTime,
                tenantId);
    }

    /** 回填令牌ID（持久化层 insert 后调用） */
    public void assignId(OAuth2AccessTokenId accessTokenId) {
        if (this.accessTokenId != null) {
            throw new IllegalStateException("AccessTokenId already assigned");
        }
        this.accessTokenId = accessTokenId;
    }

    /** 令牌是否已过期 */
    public boolean isExpired() {
        return expiresTime == null || expiresTime.isBefore(LocalDateTime.now());
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public OAuth2AccessToken setTenantId(Long tenantId) {
        this.tenantId = tenantId;
        return this;
    }
}
