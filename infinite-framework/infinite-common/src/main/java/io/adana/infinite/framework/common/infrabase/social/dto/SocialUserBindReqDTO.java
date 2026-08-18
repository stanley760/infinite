package io.adana.infinite.framework.common.infrabase.social.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 社交用户绑定请求
 *
 * @author stanley
 */
@Data
@Schema(description = "社交用户绑定请求")
public class SocialUserBindReqDTO implements Serializable {

    @Schema(description = "用户编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "用户编号不能为空")
    private Long userId;

    @Schema(description = "用户类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "2")
    @NotNull(message = "用户类型不能为空")
    private Integer userType;

    @Schema(description = "社交平台类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "社交平台类型不能为空")
    private Integer socialType;

    @Schema(description = "授权码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "授权码不能为空")
    private String code;

    @Schema(description = "state（CSRF 防护）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "state 不能为空")
    private String state;
}
