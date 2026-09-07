package io.adana.infinite.framework.common.infrabase.sms.enums;

import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 短信场景枚举
 *
 * <p>每个场景绑定一个短信模板业务编码（{@code t_infra_sms_template.code}）， 模板与渠道由 infrabase 数据驱动，调用方仅感知场景。
 *
 * @author stanley
 */
@Getter
@AllArgsConstructor
public enum SmsSceneEnum {
    ADMIN_LOGIN(1, "admin_login_captcha", "管理员登录"),
    ADMIN_RESET_PASSWORD(2, "admin_reset_password_captcha", "管理员重置密码"),
    MEMBER_LOGIN(101, "member_login_captcha", "会员登录"),
    MEMBER_RESET_PASSWORD(102, "member_reset_password_captcha", "会员重置密码");

    private final Integer scene;

    /** 短信模板业务编码（t_infra_sms_template.code） */
    private final String templateCode;

    private final String description;

    /** 按 scene 值解析枚举；未知场景抛异常（防配置漂移静默失败） */
    public static SmsSceneEnum sceneOf(Integer scene) {
        return Arrays.stream(values())
                .filter(e -> e.getScene().equals(scene))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知短信场景: " + scene));
    }
}
