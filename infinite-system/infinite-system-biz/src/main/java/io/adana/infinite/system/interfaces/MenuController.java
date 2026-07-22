package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.command.menu.MenuCommandHandler;
import io.adana.infinite.system.application.command.menu.MenuCreateCommand;
import io.adana.infinite.system.application.command.menu.MenuUpdateCommand;
import io.adana.infinite.system.application.query.MenuQueryHandler;
import io.adana.infinite.system.dto.query.MenuListQuery;
import io.adana.infinite.system.dto.response.MenuResponse;
import io.adana.infinite.system.dto.response.MenuSimpleResponse;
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
 * <p>直接注入命令/查询处理器，消除应用服务门面层的冗余转发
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
    private final MenuQueryHandler menuQueryHandler;

    // ==================== 菜单 CRUD ====================

    @PostMapping
    @Operation(summary = "创建菜单")
    @PreAuthorize("@ss.hasPermission('system::menu:create')")
    public Long createMenu(@Valid @RequestBody MenuCreateCommand command) {
        return menuCommandHandler.handleCreate(command);
    }

    @PutMapping("/{menuId}")
    @Operation(summary = "更新菜单")
    @PreAuthorize("@ss.hasPermission('system::menu:update')")
    public void updateMenu(
            @Parameter(description = "菜单ID") @PathVariable Long menuId,
            @Valid @RequestBody MenuUpdateCommand command) {
        command.setMenuId(menuId);
        menuCommandHandler.handleUpdate(command);
    }

    @DeleteMapping("/{menuId}")
    @Operation(summary = "删除菜单")
    @PreAuthorize("@ss.hasPermission('system::menu:delete')")
    public void deleteMenu(@Parameter(description = "菜单ID") @PathVariable Long menuId) {
        menuCommandHandler.handleDelete(menuId);
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除菜单")
    @PreAuthorize("@ss.hasPermission('system::menu:delete')")
    public void deleteMenus(@RequestBody List<Long> menuIds) {
        menuCommandHandler.handleBatchDelete(menuIds);
    }

    // ==================== 菜单查询 ====================

    @GetMapping("/list")
    @Operation(summary = "获取菜单列表", description = "用于【菜单管理】界面")
    @PreAuthorize("@ss.hasPermission('system::menu:query')")
    public List<MenuResponse> getMenuList(MenuListQuery query) {
        return menuQueryHandler.findList(query);
    }

    @GetMapping("/{menuId}")
    @Operation(summary = "查询菜单详情")
    @PreAuthorize("@ss.hasPermission('system::menu:query')")
    public MenuResponse queryMenuDetail(
            @Parameter(description = "菜单ID") @PathVariable Long menuId) {
        return menuQueryHandler.findById(menuId);
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获取菜单精简列表", description = "只包含启用的菜单，用于【角色分配菜单】功能的选项")
    public List<MenuSimpleResponse> getSimpleMenuList() {
        return menuQueryHandler.findSimpleList();
    }
}
