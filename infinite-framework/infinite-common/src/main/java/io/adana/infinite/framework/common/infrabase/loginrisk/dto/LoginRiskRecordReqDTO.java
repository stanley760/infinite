package io.adana.infinite.framework.common.infrabase.loginrisk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 登录结果记录请求
 *
 * @author stanley
 */
@Data
@Schema(description = "登录结果记录请求")
public class LoginRiskRecordReqDTO implements Serializable {

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED, example = "admin")
    @NotEmpty(message = "用户名不能为空")
    private String username;

    @Schema(
            description = "客户端 IP",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "192.168.1.1")
    @NotEmpty(message = "客户端 IP 不能为空")
    private String clientIp;

    @Schema(description = "是否登录成功", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "登录结果不能为空")
    private Boolean success;
}
