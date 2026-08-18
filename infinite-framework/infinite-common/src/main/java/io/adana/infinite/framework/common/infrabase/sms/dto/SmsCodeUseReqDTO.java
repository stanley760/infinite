package io.adana.infinite.framework.common.infrabase.sms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 短信验证码使用（校验并消费）请求
 *
 * @author stanley
 */
@Data
@Schema(description = "短信验证码使用请求")
public class SmsCodeUseReqDTO implements Serializable {

    @Schema(
            description = "手机号",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "13800138000")
    @NotEmpty(message = "手机号不能为空")
    private String mobile;

    @Schema(description = "场景类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "场景类型不能为空")
    private Integer scene;

    @Schema(description = "验证码", requiredMode = Schema.RequiredMode.REQUIRED, example = "1234")
    @NotEmpty(message = "验证码不能为空")
    private String code;

    @Schema(
            description = "客户端 IP",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "192.168.1.1")
    @NotEmpty(message = "客户端 IP 不能为空")
    private String clientIp;
}
