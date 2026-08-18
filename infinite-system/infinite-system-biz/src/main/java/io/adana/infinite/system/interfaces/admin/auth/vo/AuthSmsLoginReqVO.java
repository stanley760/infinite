package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;
import lombok.Data;

/**
 * 短信登录请求
 *
 * @author stanley
 */
@Data
@Schema(description = "短信登录请求")
public class AuthSmsLoginReqVO implements Serializable {

    @Schema(
            description = "手机号",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "13800138000")
    @NotEmpty(message = "手机号不能为空")
    private String mobile;

    @Schema(description = "短信验证码", requiredMode = Schema.RequiredMode.REQUIRED, example = "1234")
    @NotEmpty(message = "短信验证码不能为空")
    private String code;
}
