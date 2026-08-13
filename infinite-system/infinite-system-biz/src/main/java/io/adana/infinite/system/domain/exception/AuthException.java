package io.adana.infinite.system.domain.exception;

import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.Getter;

/**
 * 认证领域异常
 *
 * @author stanley
 */
@Getter
public enum AuthException implements ResultCode {

    AUTH_LOGIN_BAD_CREDENTIALS(4001, "用户名或密码错误"),
    AUTH_LOGIN_USER_DISABLED(4002, "用户已被禁用，无法登录"),
    AUTH_LOGIN_USER_LOCKED(4003, "用户已被锁定，无法登录"),
    AUTH_TOKEN_INVALID(4004, "令牌无效或已过期"),
    AUTH_USER_NOT_EXISTS(4005, "用户不存在");

    private final int code;
    private final String msg;

    AuthException(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
