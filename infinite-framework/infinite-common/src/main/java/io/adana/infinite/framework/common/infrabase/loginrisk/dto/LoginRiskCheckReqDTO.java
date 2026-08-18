package io.adana.infinite.framework.common.infrabase.loginrisk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;
import lombok.Data;

/**
 * 登录风控检查请求
 *
 * @author stanley
 */
@Data
@Schema(description = "登录风控检查请求")
public class LoginRiskCheckReqDTO implements Serializable {

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED, example = "admin")
    @NotEmpty(message = "用户名不能为空")
    private String username;

    @Schema(
            description = "客户端 IP",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "192.168.1.1")
    @NotEmpty(message = "客户端 IP 不能为空")
    private String clientIp;
}
