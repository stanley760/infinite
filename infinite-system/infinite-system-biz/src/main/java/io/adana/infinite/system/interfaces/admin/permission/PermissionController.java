package io.adana.infinite.system.interfaces.admin.permission;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.permission.PermissionCommandHandler;
import io.adana.infinite.system.application.command.permission.RoleDataScopeAssignCommand;
import io.adana.infinite.system.application.command.permission.RoleMenuAssignCommand;
import io.adana.infinite.system.application.command.permission.UserRoleAssignCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 权限控制器
 *
 * <p>管理角色-菜单关联、用户-角色关联、角色数据权限等权限分配操作。 参照 yudao PermissionController，将权限分配从 Role/User Controller
 * 中独立出来。
 *
 * <p>遵循 CQRS 模式：写操作委托 PermissionCommandHandler，读操作委托 PermissionQueryHandler。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/permissions")
@RequiredArgsConstructor
@Tag(name = "权限管理", description = "权限分配相关接口")
public class PermissionController {

    private final PermissionCommandHandler permissionCommandHandler;

    @PostMapping("/assign-role-menu")
    @Operation(summary = "赋予角色菜单")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-role-menu')")
    public BaseResponse<Boolean> assignRoleMenu(@Valid @RequestBody RoleMenuAssignCommand command) {
        return BaseResponse.of(permissionCommandHandler.handleAssignRoleMenu(command), "赋予角色菜单失败");
    }

    // ==================== 角色数据权限 ====================

    @PostMapping("/assign-role-data-scope")
    @Operation(summary = "赋予角色数据权限")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-role-data-scope')")
    public BaseResponse<Boolean> assignRoleDataScope(
            @Valid @RequestBody RoleDataScopeAssignCommand command) {
        return BaseResponse.of(
                permissionCommandHandler.handleAssignRoleDataScope(command), "赋予角色数据权限失败");
    }

    @PostMapping("/assign-user-role")
    @Operation(summary = "赋予用户角色")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-user-role')")
    public BaseResponse<Boolean> assignUserRole(@Valid @RequestBody UserRoleAssignCommand command) {
        return BaseResponse.of(permissionCommandHandler.handleAssignUserRole(command), "赋予用户角色失败");
    }
}
