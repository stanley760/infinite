package io.adana.infinite.framework.common.infrabase.sms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 短信场景枚举
 *
 * @author stanley
 */
@Getter
@AllArgsConstructor
public enum SmsSceneEnum {
    ADMIN_LOGIN(1, "管理员登录"),
    ADMIN_RESET_PASSWORD(2, "管理员重置密码"),
    MEMBER_LOGIN(101, "会员登录"),
    MEMBER_RESET_PASSWORD(102, "会员重置密码");

    private final Integer scene;
    private final String description;
}
