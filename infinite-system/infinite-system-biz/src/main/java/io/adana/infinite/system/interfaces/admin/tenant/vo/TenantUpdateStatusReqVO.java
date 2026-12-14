package io.adana.infinite.system.interfaces.admin.tenant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * 更新租户状态请求（启用 / 停用）
 *
 * @author stanley
 */
@Data
@Schema(description = "更新租户状态请求")
public class TenantUpdateStatusReqVO implements Serializable {

    @Schema(description = "租户编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "租户编号不能为空")
    private Long id;

    @Schema(
            description = "租户状态：0-禁用，1-启用",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "0")
    @NotNull(message = "租户状态不能为空")
    private Integer status;
}
