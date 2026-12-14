package io.adana.infinite.system.interfaces.admin.menu;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.menu.MenuCommandHandler;
import io.adana.infinite.system.application.command.menu.MenuCreateCommand;
import io.adana.infinite.system.application.command.menu.MenuUpdateCommand;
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
 * 菜单控制器
 *
 * <p>菜单是全局数据（所有租户共用一份），增删改仅限系统租户的成员：普通租户的管理员即使拥有菜单权限，也不能修改影响所有租户的菜单。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/menus")
@RequiredArgsConstructor
@Tag(name = "菜单管理", description = "菜单相关接口")
public class MenuController {

    private final MenuCommandHandler menuCommandHandler;

    @PostMapping
    @Operation(summary = "创建菜单")
    @PreAuthorize(
            "@ss.hasPermission('system::menu:create') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Long> createMenu(@Valid @RequestBody MenuCreateCommand command) {
        return BaseResponse.success(menuCommandHandler.handleCreate(command));
    }

    @PutMapping("/{menuId}")
    @Operation(summary = "更新菜单")
    @PreAuthorize(
            "@ss.hasPermission('system::menu:update') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Boolean> updateMenu(
            @Parameter(description = "菜单ID") @PathVariable Long menuId,
            @Valid @RequestBody MenuUpdateCommand command) {
        command.setMenuId(menuId);
        return BaseResponse.of(menuCommandHandler.handleUpdate(command), "更新菜单失败");
    }

    @DeleteMapping("/{menuId}")
    @Operation(summary = "删除菜单")
    @PreAuthorize(
            "@ss.hasPermission('system::menu:delete') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Boolean> deleteMenu(
            @Parameter(description = "菜单ID") @PathVariable Long menuId) {
        return BaseResponse.of(menuCommandHandler.handleDelete(menuId), "删除菜单失败");
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除菜单")
    @PreAuthorize(
            "@ss.hasPermission('system::menu:delete') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Boolean> deleteMenus(@RequestBody List<Long> menuIds) {
        return BaseResponse.of(menuCommandHandler.handleBatchDelete(menuIds), "批量删除菜单失败");
    }
}
