package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;
import lombok.Data;

/**
 * 注册请求
 *
 * @author stanley
 */
@Data
@Schema(description = "注册请求")
public class AuthRegisterReqVO implements Serializable {

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED, example = "newuser")
    @NotEmpty(message = "用户名不能为空")
    private String username;

    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED, example = "pass1234")
    @NotEmpty(message = "密码不能为空")
    private String password;

    @Schema(description = "昵称", example = "新用户")
    private String nickname;

    @Schema(description = "手机号（可选，全局唯一）", example = "15601691300")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String mobile;

    // ========== 注册时同时绑定社交账号（可选，快捷登录两步流程：授权 → 补账号 → 注册即绑定） ==========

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

    // ========== 验证码 ==========

    @Schema(description = "验证码 key", example = "a1b2c3d4")
    private String captchaKey;

    @Schema(description = "验证码答案", example = "123")
    private String captchaVerification;
}
