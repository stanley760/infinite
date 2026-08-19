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
    AUTH_USER_NOT_EXISTS(4005, "用户不存在"),
    AUTH_LOGIN_CAPTCHA_CODE_ERROR(4006, "验证码不正确"),
    AUTH_THIRD_LOGIN_NOT_BIND(4007, "未绑定社交用户，无法社交登录"),
    AUTH_MOBILE_NOT_EXISTS(4008, "手机号不存在"),
    AUTH_USER_MOBILE_NOT_EXISTS(4009, "手机号未注册用户"),
    AUTH_LOGIN_RISK_BLOCKED(4010, "登录被限制，请稍后重试"),
    SOCIAL_USER_NOT_FOUND(4011, "社交用户不存在"),
    AUTH_SMS_CODE_ERROR(4012, "短信验证码错误或已过期"),
    AUTH_SMS_SEND_TOO_FREQUENT(4013, "短信发送过于频繁，请稍后重试"),
    AUTH_SOCIAL_BIND_NOT_EXISTS(4014, "该平台未绑定社交账号");

    private final int code;
    private final String msg;

    AuthException(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
