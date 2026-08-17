package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;
import lombok.Data;

/**
 * 登录请求
 *
 * @author stanley
 */
@Data
@Schema(description = "登录请求")
public class AuthLoginReqVO implements Serializable {

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED, example = "admin")
    @NotEmpty(message = "用户名不能为空")
    private String username;

    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED, example = "admin123")
    @NotEmpty(message = "密码不能为空")
    private String password;
}
