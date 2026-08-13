package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import java.util.List;
import lombok.Getter;

/**
 * OAuth2 客户端聚合根
 *
 * <p>客户端配置为全局数据（不区分租户）。 管理后台登录固定使用 {@code clientId = "default"}。 客户端配置提供访问/刷新令牌的有效期。
 *
 * @author stanley
 */
@Getter
public class OAuth2Client extends AggregateRoot {

    private Long id;
    private final String clientId;
    private String secret;
    private String name;
    private Integer status;
    private Integer accessTokenValiditySeconds;
    private Integer refreshTokenValiditySeconds;
    private List<String> scopes;
    private List<String> authorizedGrantTypes;

    private OAuth2Client(String clientId, String name) {
        super();
        this.clientId = clientId;
        this.name = name;
        this.status = CommonStatusEnum.ENABLE.getStatus();
    }

    public static OAuth2Client create(String clientId, String name) {
        return new OAuth2Client(clientId, name);
    }

    /** 客户端是否有效（存在且启用） */
    public boolean isValid() {
        return !isDeleted() && CommonStatusEnum.isEnable(this.status);
    }

    /** 访问令牌有效期（秒），默认 7200 */
    public int getAccessTokenValidity() {
        return accessTokenValiditySeconds != null && accessTokenValiditySeconds > 0
                ? accessTokenValiditySeconds
                : 7200;
    }

    /** 刷新令牌有效期（秒），默认 30 天 */
    public int getRefreshTokenValidity() {
        return refreshTokenValiditySeconds != null && refreshTokenValiditySeconds > 0
                ? refreshTokenValiditySeconds
                : 2592000;
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public OAuth2Client setId(Long id) {
        this.id = id;
        return this;
    }

    public OAuth2Client setSecret(String secret) {
        this.secret = secret;
        return this;
    }

    public OAuth2Client setName(String name) {
        this.name = name;
        return this;
    }

    public OAuth2Client setStatus(Integer status) {
        this.status = status;
        return this;
    }

    public OAuth2Client setAccessTokenValiditySeconds(Integer accessTokenValiditySeconds) {
        this.accessTokenValiditySeconds = accessTokenValiditySeconds;
        return this;
    }

    public OAuth2Client setRefreshTokenValiditySeconds(Integer refreshTokenValiditySeconds) {
        this.refreshTokenValiditySeconds = refreshTokenValiditySeconds;
        return this;
    }

    public OAuth2Client setScopes(List<String> scopes) {
        this.scopes = scopes;
        return this;
    }

    public OAuth2Client setAuthorizedGrantTypes(List<String> authorizedGrantTypes) {
        this.authorizedGrantTypes = authorizedGrantTypes;
        return this;
    }
}
