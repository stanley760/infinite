package io.adana.infinite.system.application.command.permission;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户角色分配命令
 *
 * <p>CQRS命令端 - 用于给用户分配角色
 *
 * @author stanley
 */
@Data
@NoArgsConstructor
@Schema(description = "用户角色分配命令")
public class UserRoleAssignCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Schema(description = "角色ID列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "角色ID列表不能为空")
    private List<Long> roleIds;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    public UserRoleAssignCommand(Long userId, List<Long> roleIds, Long operatorId) {
        this.userId = userId;
        this.roleIds = roleIds;
        this.operatorId = operatorId;
    }
}
