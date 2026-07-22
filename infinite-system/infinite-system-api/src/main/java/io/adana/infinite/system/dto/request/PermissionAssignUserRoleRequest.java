package io.adana.infinite.system.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/** 用户分配角色请求 */
@Data
@Schema(description = "用户分配角色请求")
public class PermissionAssignUserRoleRequest implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Schema(description = "角色ID集合", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "角色ID集合不能为空")
    private Set<Long> roleIds;
}
