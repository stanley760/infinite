package io.adana.infinite.security.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 安全配置属性
 * <p>
 * 配置JWT和安全相关的参数
 * </p>
 */
@Data
@Validated
@ConfigurationProperties(prefix = "infinite.security")
public class SecurityProperties {


    /**
     * JWT header名称
     */
    private String headerName = "Authorization";

    /**
     * JWT token前缀
     */
    private String tokenPrefix = "Bearer ";

    /**
     * 是否启用安全
     */
    private Boolean enabled = true;
    /**
     * JWT密钥
     */
    private String secret = "infinite-secret-key-2024";

    /**
     * JWT过期时间（秒）
     */
    private Long expiration = 7200L;
    /**
     * 是否启用JWT认证
     */
    private Boolean jwtEnabled = true;

    /**
     * 是否启用权限校验
     */
    private Boolean permissionEnabled = true;

    /**
     * 是否启用数据权限
     */
    private Boolean dataPermissionEnabled = true;

    /**
     * 白名单（不需要认证的路径）
     */
    private String[] whiteList = {
            "/api/v1/auth/login",
            "/api/v1/auth/logout",
            "/api/v1/auth/refresh",
            "/swagger-ui/**",
            "/swagger-resources/**",
            "/v3/api-docs/**",
            "/webjars/**",
            "/favicon.ico",
            "/actuator/**"
    };
}
