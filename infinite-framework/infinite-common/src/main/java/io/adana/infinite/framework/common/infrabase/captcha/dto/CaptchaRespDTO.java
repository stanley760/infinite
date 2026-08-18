package io.adana.infinite.framework.common.infrabase.captcha.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 验证码生成响应
 *
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "验证码生成响应")
public class CaptchaRespDTO implements Serializable {

    @Schema(description = "验证码 key（校验时传回）", example = "a1b2c3d4e5f6")
    private String captchaKey;

    @Schema(description = "背景图 Base64（滑块/点选）", example = "data:image/png;base64,...")
    private String backgroundImage;

    @Schema(description = "滑块图 Base64（仅滑块类型）", example = "data:image/png;base64,...")
    private String sliderImage;

    @Schema(description = "验证码类型", example = "SLIDER")
    private String type;
}
