package io.adana.infinite.system.interfaces.admin.tenant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/**
 * 租户套餐响应
 *
 * @author stanley
 */
@Data
@Schema(description = "租户套餐响应")
public class TenantPackageRespVO implements Serializable {

    @Schema(description = "套餐编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long id;

    @Schema(description = "套餐名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "标准版")
    private String name;

    @Schema(
            description = "套餐状态：0-禁用，1-启用",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "1")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "套餐包含的菜单编号", requiredMode = Schema.RequiredMode.REQUIRED)
    private Set<Long> menuIds;
}
