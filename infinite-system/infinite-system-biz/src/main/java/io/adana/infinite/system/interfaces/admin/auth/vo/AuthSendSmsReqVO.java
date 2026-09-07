package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;
import lombok.Data;

/**
 * 发送短信验证码请求（管理员登录场景）
 *
 * <p>图形验证码前置校验（scene=sms，防短信轰炸）；60s/手机号频控由 infrabase 侧 Redis 限流兜底。
 *
 * @author stanley
 */
@Data
@Schema(description = "发送短信验证码请求")
public class AuthSendSmsReqVO implements Serializable {

    @Schema(
            description = "手机号",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "15601691300")
    @NotEmpty(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String mobile;

    @Schema(description = "图形验证码 key（前端以 scene=sms 生成）", example = "a1b2c3d4")
    private String captchaKey;

    @Schema(description = "图形验证码答案", example = "123")
    private String captchaVerification;
}
