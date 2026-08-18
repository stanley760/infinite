package io.adana.infinite.system.interfaces.admin.menu;

import io.adana.infinite.system.application.command.menu.query.MenuQueryHandler;
import io.adana.infinite.system.dto.query.MenuListQuery;
import io.adana.infinite.system.dto.response.MenuResponse;
import io.adana.infinite.system.dto.response.MenuSimpleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 菜单查询
 *
 * <p>直接注入查询处理器
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/menus/query")
@RequiredArgsConstructor
@Tag(name = "菜单查询", description = "菜单查询相关接口")
public class MenuQueryController {

    private final MenuQueryHandler menuQueryHandler;

    @GetMapping("/list")
    @Operation(summary = "获取菜单列表", description = "用于【菜单管理】界面")
    @PreAuthorize("@ss.hasPermission('system::menu:query')")
    public List<MenuResponse> getMenuList(MenuListQuery query) {
        return menuQueryHandler.findList(query);
    }

    @GetMapping("/list-by-tenant")
    @Operation(summary = "获取当前租户可用的菜单列表", description = "用于【菜单管理】界面，按租户套餐过滤")
    @PreAuthorize("@ss.hasPermission('system::menu:query')")
    public List<MenuResponse> getMenuListByTenant(MenuListQuery query) {
        return menuQueryHandler.findListByTenant(query);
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
