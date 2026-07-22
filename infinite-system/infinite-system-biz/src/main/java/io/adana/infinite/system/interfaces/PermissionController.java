package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.command.permission.PermissionCommandHandler;
import io.adana.infinite.system.application.command.permission.RoleDataScopeAssignCommand;
import io.adana.infinite.system.application.command.permission.RoleMenuAssignCommand;
import io.adana.infinite.system.application.command.permission.UserRoleAssignCommand;
import io.adana.infinite.system.application.query.PermissionQueryHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Set;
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
    private final PermissionQueryHandler permissionQueryHandler;

    // ==================== 角色-菜单权限 ====================

    @GetMapping("/role-menus")
    @Operation(summary = "获得角色拥有的菜单编号集合")
    @Parameter(name = "roleId", description = "角色编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-role-menu')")
    public Set<Long> getRoleMenuIds(@RequestParam("roleId") Long roleId) {
        return permissionQueryHandler.getRoleMenuIds(roleId);
    }

    @PostMapping("/assign-role-menu")
    @Operation(summary = "赋予角色菜单")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-role-menu')")
    public void assignRoleMenu(@Valid @RequestBody RoleMenuAssignCommand command) {
        permissionCommandHandler.handleAssignRoleMenu(command);
    }

    // ==================== 角色数据权限 ====================

    @PostMapping("/assign-role-data-scope")
    @Operation(summary = "赋予角色数据权限")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-role-data-scope')")
    public void assignRoleDataScope(@Valid @RequestBody RoleDataScopeAssignCommand command) {
        permissionCommandHandler.handleAssignRoleDataScope(command);
    }

    // ==================== 用户-角色权限 ====================

    @GetMapping("/user-roles")
    @Operation(summary = "获得用户拥有的角色编号集合")
    @Parameter(name = "userId", description = "用户编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-user-role')")
    public Set<Long> getUserRoleIds(@RequestParam("userId") Long userId) {
        return permissionQueryHandler.getUserRoleIds(userId);
    }

    @PostMapping("/assign-user-role")
    @Operation(summary = "赋予用户角色")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-user-role')")
    public void assignUserRole(@Valid @RequestBody UserRoleAssignCommand command) {
        permissionCommandHandler.handleAssignUserRole(command);
    }
}
