package io.adana.infinite.framework.common.infrabase.captcha.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;
import lombok.Data;

/**
 * 验证码校验请求
 *
 * @author stanley
 */
@Data
@Schema(description = "验证码校验请求")
public class CaptchaVerifyReqDTO implements Serializable {

    @Schema(description = "业务场景", requiredMode = Schema.RequiredMode.REQUIRED, example = "login")
    @NotEmpty(message = "业务场景不能为空")
    private String scene;

    @Schema(description = "验证码 key（生成时返回）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "验证码 key 不能为空")
    private String captchaKey;

    @Schema(description = "验证码答案（滑块偏移量/点选坐标/文字验证码）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "验证码答案不能为空")
    private String captchaVerification;
}
