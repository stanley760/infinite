package io.adana.infinite.system.domain.exception;

import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.Getter;

/**
 * OAuth2 领域异常
 *
 * <p>使用枚举承载异常码，配合 {@link io.adana.infinite.framework.common.exception.Asserts} 使用。
 *
 * @author stanley
 */
@Getter
public enum OAuth2DomainException implements ResultCode {
    OAUTH2_CLIENT_NOT_EXISTS(3001, "OAuth2 客户端不存在"),
    OAUTH2_CLIENT_DISABLED(3002, "OAuth2 客户端已禁用"),
    OAUTH2_ACCESS_TOKEN_NOT_EXISTS(3003, "访问令牌不存在"),
    OAUTH2_ACCESS_TOKEN_EXPIRED(3004, "访问令牌已过期"),
    OAUTH2_REFRESH_TOKEN_NOT_EXISTS(3005, "刷新令牌不存在"),
    OAUTH2_REFRESH_TOKEN_EXPIRED(3006, "刷新令牌已过期"),
    OAUTH2_REFRESH_TOKEN_CLIENT_MISMATCH(3007, "刷新令牌的客户端编号不正确"),
    OAUTH2_TOKEN_PARAM_ERROR(3008, "令牌参数错误"),
    OAUTH2_ACCESS_TOKEN_INVALID(3009, "访问令牌无效"),
    OAUTH2_ACCESS_TOKEN_REVOKED(3010, "访问令牌已吊销"),
    OAUTH2_REFRESH_TOKEN_REUSED(3011, "刷新令牌已被使用，判定泄露，令牌族已全部吊销");

    private final int code;
    private final String msg;

    OAuth2DomainException(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
