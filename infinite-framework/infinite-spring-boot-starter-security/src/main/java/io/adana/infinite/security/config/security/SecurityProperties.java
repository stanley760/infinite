package io.adana.infinite.security.config.security;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 安全配置属性
 *
 * <p>配置JWT和安全相关的参数
 *
 * @author ss
 */
@Data
@Validated
@ConfigurationProperties(prefix = "infinite.security")
public class SecurityProperties {

    /** HTTP 请求时，访问令牌的请求 Header */
    @NotEmpty(message = "Token Header 不能为空")
    private String tokenHeader = "Authorization";

    /**
     * HTTP 请求时，访问令牌的请求参数
     *
     * <p>初始目的：解决 WebSocket 无法通过 header 传参，只能通过 token 参数拼接
     */
    @NotEmpty(message = "Token Parameter 不能为空")
    private String tokenParameter = "token";

    /** mock 模式的开关 */
    @NotNull(message = "mock 模式的开关不能为空")
    private Boolean mockEnable = false;

    /** mock 模式的密钥 一定要配置密钥，保证安全性 */
    @NotEmpty(message = "mock 模式的密钥不能为空")
    private String mockSecret = "test";

    /** 免登录的 URL 列表 */
    private List<String> permitAllUrls = Collections.emptyList();

    /** PasswordEncoder 加密复杂度，越高开销越大 */
    private Integer passwordEncoderLength = 4;

    /** JWT 本地验签配置（校验方） */
    private Jwt jwt = new Jwt();

    /** 网关 login-user header 信任配置 */
    private LoginUser loginUser = new LoginUser();

    /**
     * JWT 本地验签配置
     *
     * <p>未配置 jwks-uri 时不启用本地验签（仅信任网关注入的 login-user header）
     */
    @Data
    public static class Jwt {

        /** 签发方标识（iss claim），须与签发方 system 配置一致 */
        private String issuer = "infinite-system";

        /** JWKS 公钥端点（system 暴露），启动拉取 + 定时刷新 + 未知 kid 强制刷新 */
        private String jwksUri;

        /** JWKS 公钥缓存刷新间隔 */
        private Duration cacheRefresh = Duration.ofMinutes(10);
    }

    /**
     * 网关 login-user header 信任配置
     *
     * <p>未配置 secret 时沿用旧行为（无条件信任 login-user header，仅靠网关剥离客户端同名 header 防御）； 配置 secret
     * 后必须验签通过才信任，验签失败回退 token 本地验签路径， 防御内网直连服务端口伪造 login-user
     */
    @Data
    public static class LoginUser {

        /**
         * HMAC-SHA256 签名密钥（与网关共享，经 Nacos 共享配置下发）
         *
         * <p>对应网关配置 {@code infinite.security.login-user.secret}，两侧必须一致
         */
        private String secret;
    }
}
