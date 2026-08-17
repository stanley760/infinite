package io.adana.infinite.framework.common.utils.jwt;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 本地验签成功后解析出的 JWT claims 载荷
 *
 * <p>claim 键名见 {@link JwtTokenConstants}，claims 设计（iss/sub/utp/tid/aud/scp/ver/jti/iat/exp）
 *
 * @author stanley
 */
@Data
public class JwtTokenClaimsDTO {

    /** 签发方（iss） */
    private String issuer;

    /** 用户 ID（sub） */
    private Long userId;

    /** 用户类型（utp） */
    private Integer userType;

    /** 租户 ID（tid），必填，缺失即拒 */
    private Long tenantId;

    /** OAuth2 客户端 ID（aud） */
    private String clientId;

    /** scopes（scp） */
    private List<String> scopes;

    /** 令牌版本（ver），吊销时 +1，校验方需与 user.token_version 比对 */
    private Long tokenVersion;

    /** 令牌唯一标识（jti），审计用 */
    private String jti;

    /** 过期时间（exp），来自 client.getAccessTokenValidity() */
    private LocalDateTime expiresTime;
}
