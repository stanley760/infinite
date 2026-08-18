package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 社交登录请求
 *
 * @author stanley
 */
@Data
@Schema(description = "社交登录请求")
public class AuthSocialLoginReqVO implements Serializable {

    @Schema(description = "社交平台类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "社交平台类型不能为空")
    private Integer type;

    @Schema(description = "授权码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "授权码不能为空")
    private String code;

    @Schema(description = "state", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "state 不能为空")
    private String state;
}
