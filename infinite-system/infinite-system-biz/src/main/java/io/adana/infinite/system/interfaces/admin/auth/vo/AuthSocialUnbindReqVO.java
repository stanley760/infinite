package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 解绑社交账号请求（需验证当前密码，防止 token 被盗后恶意解绑换绑）
 *
 * @author stanley
 */
@Data
@Schema(description = "解绑社交账号请求")
public class AuthSocialUnbindReqVO implements Serializable {

    @Schema(description = "社交平台类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "社交平台类型不能为空")
    private Integer type;

    @Schema(description = "当前密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "密码不能为空")
    private String password;
}
