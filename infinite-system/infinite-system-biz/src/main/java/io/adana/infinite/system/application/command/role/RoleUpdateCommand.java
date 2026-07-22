package io.adana.infinite.system.application.command.role;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/** 更新角色命令 */
@Data
@Schema(description = "更新角色命令")
public class RoleUpdateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    @Schema(description = "角色名称", example = "管理员")
    private String name;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "数据权限范围 (0-本人 1-本部门及以下 2-本部门 3-自定义 4-全部)", example = "0")
    private Integer dataScope;

    @Schema(description = "数据权限部门ID集合（数据权限范围为自定义时使用）")
    private Set<Long> dataScopeDeptIds;

    @Schema(description = "状态 (0-禁用 1-启用)", example = "1")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
