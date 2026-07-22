package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.command.role.RoleCommandHandler;
import io.adana.infinite.system.application.command.role.RoleCreateCommand;
import io.adana.infinite.system.application.command.role.RoleUpdateCommand;
import io.adana.infinite.system.application.query.RoleQueryHandler;
import io.adana.infinite.system.dto.query.RolePageQuery;
import io.adana.infinite.system.dto.response.RolePageResponse;
import io.adana.infinite.system.dto.response.RoleResponse;
import io.adana.infinite.system.dto.response.RoleSimpleResponse;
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
 * <p>直接注入命令/查询处理器，消除应用服务门面层的冗余转发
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
    private final RoleQueryHandler roleQueryHandler;

    // ==================== 角色 CRUD ====================

    @PostMapping
    @Operation(summary = "创建角色")
    @PreAuthorize("@ss.hasPermission('system::role:create')")
    public Long createRole(@Valid @RequestBody RoleCreateCommand command) {
        return roleCommandHandler.handleCreate(command);
    }

    @PutMapping("/{roleId}")
    @Operation(summary = "更新角色")
    @PreAuthorize("@ss.hasPermission('system::role:update')")
    public void updateRole(
            @Parameter(description = "角色ID") @PathVariable Long roleId,
            @Valid @RequestBody RoleUpdateCommand command) {
        command.setRoleId(roleId);
        roleCommandHandler.handleUpdate(command);
    }

    @DeleteMapping("/{roleId}")
    @Operation(summary = "删除角色")
    @PreAuthorize("@ss.hasPermission('system::role:delete')")
    public void deleteRole(@Parameter(description = "角色ID") @PathVariable Long roleId) {
        roleCommandHandler.handleDelete(roleId);
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除角色")
    @PreAuthorize("@ss.hasPermission('system::role:delete')")
    public void deleteRoles(@RequestBody List<Long> roleIds) {
        roleCommandHandler.handleBatchDelete(roleIds);
    }

    // ==================== 角色查询 ====================

    @PostMapping("/page")
    @Operation(summary = "分页查询角色")
    @PreAuthorize("@ss.hasPermission('system::role:query')")
    public RolePageResponse queryRolePage(@RequestBody RolePageQuery query) {
        return roleQueryHandler.findPage(query);
    }

    @GetMapping("/{roleId}")
    @Operation(summary = "查询角色详情")
    @PreAuthorize("@ss.hasPermission('system::role:query')")
    public RoleResponse queryRoleDetail(
            @Parameter(description = "角色ID") @PathVariable Long roleId) {
        return roleQueryHandler.findById(roleId);
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获取角色精简列表", description = "只包含启用的角色，主要用于前端的下拉选项")
    public List<RoleSimpleResponse> getSimpleRoleList() {
        return roleQueryHandler.findSimpleList();
    }
}
