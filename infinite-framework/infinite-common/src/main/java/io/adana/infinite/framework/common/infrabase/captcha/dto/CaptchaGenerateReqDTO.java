package io.adana.infinite.framework.common.infrabase.captcha.dto;

import io.adana.infinite.framework.common.infrabase.captcha.enums.CaptchaTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;
import lombok.Data;

/**
 * 验证码生成请求
 *
 * @author stanley
 */
@Data
@Schema(description = "验证码生成请求")
public class CaptchaGenerateReqDTO implements Serializable {

    @Schema(
            description = "业务场景（如 login/register/reset-password）",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "login")
    @NotEmpty(message = "业务场景不能为空")
    private String scene;

    @Schema(description = "验证码类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "SLIDER")
    private String type = CaptchaTypeEnum.SLIDER.name();
}
