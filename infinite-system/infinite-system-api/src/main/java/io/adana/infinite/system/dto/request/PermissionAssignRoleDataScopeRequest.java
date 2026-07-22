package io.adana.infinite.system.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/** 角色分配数据权限请求 */
@Data
@Schema(description = "角色分配数据权限请求")
public class PermissionAssignRoleDataScopeRequest implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    @Schema(description = "数据权限范围", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "数据权限范围不能为空")
    private Integer dataScope;

    @Schema(description = "数据权限部门ID集合（数据权限范围为自定义时必填）")
    private Set<Long> dataScopeDeptIds;
}
