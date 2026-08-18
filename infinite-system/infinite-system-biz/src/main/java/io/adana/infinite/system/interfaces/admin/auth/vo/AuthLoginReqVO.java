package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

/**
 * 登录请求
 *
 * <p>支持账号密码登录 + 可选社交绑定（socialType 非空时同时绑定社交用户）。 验证码字段由调用方通过 infrabase CaptchaCommonApi 校验，此 VO
 * 仅承载验证码 key + 答案。
 *
 * @author stanley
 */
@Data
@Schema(description = "登录请求")
public class AuthLoginReqVO implements Serializable {

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED, example = "admin")
    @NotEmpty(message = "用户名不能为空")
    @Length(min = 4, max = 30, message = "账号长度为 4-30 位")
    private String username;

    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED, example = "admin123")
    @NotEmpty(message = "密码不能为空")
    private String password;

    // ========== 验证码 ==========

    @Schema(description = "验证码 key（infrabase 生成时返回）", example = "a1b2c3d4")
    private String captchaKey;

    @Schema(description = "验证码答案（滑块偏移量等）", example = "123")
    private String captchaVerification;

    // ========== 绑定社交登录时，需要传递如下参数 ==========

    @Schema(description = "社交平台的类型", example = "10")
    private Integer socialType;

    @Schema(description = "授权码", example = "1024")
    private String socialCode;

    @Schema(description = "state", example = "9b2ffbc1-7425-4155-9894-9d5c08541d62")
    private String socialState;

    @AssertTrue(message = "授权码不能为空")
    public boolean isSocialCodeValid() {
        return socialType == null || (socialCode != null && !socialCode.isEmpty());
    }

    @AssertTrue(message = "授权 state 不能为空")
    public boolean isSocialStateValid() {
        return socialType == null || (socialState != null && !socialState.isEmpty());
    }
}
