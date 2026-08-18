package io.adana.infinite.infrabase.api.loginlog;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 登录日志类型枚举
 *
 * @author stanley
 */
@Getter
@AllArgsConstructor
public enum LoginLogTypeEnum {
    LOGIN_USERNAME(100, "账号密码登录"),
    LOGIN_MOBILE(101, "短信登录"),
    LOGIN_SOCIAL(102, "社交登录"),
    LOGOUT_SELF(200, "主动注销"),
    LOGOUT_OTHER(201, "强制注销");
    private final Integer type;
    private final String description;
}
