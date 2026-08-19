package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 绑定社交账号请求（登录态，个人中心）
 *
 * @author stanley
 */
@Data
@Schema(description = "绑定社交账号请求")
public class AuthSocialBindReqVO implements Serializable {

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
