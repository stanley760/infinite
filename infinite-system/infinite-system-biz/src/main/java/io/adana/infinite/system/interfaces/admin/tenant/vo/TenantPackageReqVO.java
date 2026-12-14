package io.adana.infinite.system.interfaces.admin.tenant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/**
 * 保存租户套餐请求（创建与更新共用，更新时编号必填）
 *
 * @author stanley
 */
@Data
@Schema(description = "保存租户套餐请求")
public class TenantPackageReqVO implements Serializable {

    @Schema(description = "套餐编号（更新时必填）", example = "1")
    private Long id;

    @Schema(description = "套餐名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "标准版")
    @NotBlank(message = "套餐名称不能为空")
    @Size(max = 30, message = "套餐名称长度不能超过30个字符")
    private String name;

    @Schema(
            description = "套餐包含的菜单编号",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "[1, 10, 11]")
    @NotEmpty(message = "套餐菜单不能为空")
    private Set<Long> menuIds;

    @Schema(description = "备注", example = "面向中小团队")
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;
}
