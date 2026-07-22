package io.adana.infinite.system.application.command.permission;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/** 角色分配菜单命令 */
@Data
@Schema(description = "角色分配菜单命令")
public class RoleMenuAssignCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    @Schema(description = "菜单ID集合", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "菜单ID集合不能为空")
    private Set<Long> menuIds;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
