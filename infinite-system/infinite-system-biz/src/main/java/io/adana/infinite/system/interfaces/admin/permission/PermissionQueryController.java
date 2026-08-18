package io.adana.infinite.system.interfaces.admin.permission;

import io.adana.infinite.system.application.command.permission.query.PermissionQueryHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 权限查询
 *
 * @author stanley
 * @version 1.0
 */
@Slf4j
@RestController
@RequestMapping("/system/permissions/query")
@RequiredArgsConstructor
@Tag(name = "权限查询", description = "权限查询相关接口")
public class PermissionQueryController {

    private final PermissionQueryHandler permissionQueryHandler;

    @GetMapping("/role-menus")
    @Operation(summary = "获得角色拥有的菜单编号集合")
    @Parameter(name = "roleId", description = "角色编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-role-menu')")
    public Set<Long> getRoleMenuIds(@RequestParam("roleId") Long roleId) {
        return permissionQueryHandler.getRoleMenuIds(roleId);
    }

    @GetMapping("/user-roles")
    @Operation(summary = "获得用户拥有的角色编号集合")
    @Parameter(name = "userId", description = "用户编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('system::permission:assign-user-role')")
    public Set<Long> getUserRoleIds(@RequestParam("userId") Long userId) {
        return permissionQueryHandler.getUserRoleIds(userId);
    }
}
