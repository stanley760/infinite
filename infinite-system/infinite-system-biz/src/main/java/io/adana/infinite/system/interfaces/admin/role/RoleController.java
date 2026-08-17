package io.adana.infinite.system.interfaces.admin.role;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.role.RoleCommandHandler;
import io.adana.infinite.system.application.command.role.RoleCreateCommand;
import io.adana.infinite.system.application.command.role.RoleUpdateCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 角色控制器
 *
 * <p>直接注入命令/查询处理器
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/roles")
@RequiredArgsConstructor
@Tag(name = "角色管理", description = "角色相关接口")
public class RoleController {

    private final RoleCommandHandler roleCommandHandler;

    // ==================== 角色 CRUD ====================

    @PostMapping
    @Operation(summary = "创建角色")
    @PreAuthorize("@ss.hasPermission('system::role:create')")
    public BaseResponse<Long> createRole(@Valid @RequestBody RoleCreateCommand command) {
        return BaseResponse.success(roleCommandHandler.handleCreate(command));
    }

    @PutMapping("/{roleId}")
    @Operation(summary = "更新角色")
    @PreAuthorize("@ss.hasPermission('system::role:update')")
    public BaseResponse<Boolean> updateRole(
            @Parameter(description = "角色ID") @PathVariable Long roleId,
            @Valid @RequestBody RoleUpdateCommand command) {
        command.setRoleId(roleId);
        return BaseResponse.of(roleCommandHandler.handleUpdate(command), "更新角色失败");
    }

    @DeleteMapping("/{roleId}")
    @Operation(summary = "删除角色")
    @PreAuthorize("@ss.hasPermission('system::role:delete')")
    public BaseResponse<Boolean> deleteRole(
            @Parameter(description = "角色ID") @PathVariable Long roleId) {
        roleCommandHandler.handleDelete(roleId);
        return BaseResponse.success(true);
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除角色")
    @PreAuthorize("@ss.hasPermission('system::role:delete')")
    public BaseResponse<Boolean> deleteRoles(@RequestBody List<Long> roleIds) {
        roleCommandHandler.handleBatchDelete(roleIds);
        return BaseResponse.success(true);
    }
}
