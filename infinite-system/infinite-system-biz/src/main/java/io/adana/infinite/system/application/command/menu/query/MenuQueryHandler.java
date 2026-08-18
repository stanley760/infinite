package io.adana.infinite.system.application.command.menu.query;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.domain.repository.MenuRepository;
import io.adana.infinite.system.dto.query.MenuListQuery;
import io.adana.infinite.system.dto.response.MenuResponse;
import io.adana.infinite.system.dto.response.MenuSimpleResponse;
import io.adana.infinite.system.infrastructure.converter.MenuConverter;
import io.adana.infinite.system.infrastructure.mapper.MenuMapper;
import io.adana.infinite.system.infrastructure.persistence.menu.MenuEntity;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — 菜单所有读操作
 *
 * <p>查询端直接使用 Mapper + PO，绕过领域模型以提升读取性能。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MenuQueryHandler {

    private final MenuMapper menuMapper;
    private final MenuRepository menuRepository;
    private final MenuConverter menuConverter;
    private final TenantQueryHandler tenantQueryHandler;

    /** 获取菜单列表（用于菜单管理界面） */
    public List<MenuResponse> findList(MenuListQuery query) {

        List<MenuEntity> entities = menuMapper.findList(query);
        return entities.stream().map(menuConverter::toResponse).collect(Collectors.toList());
    }

    /**
     * 获取当前租户可用的菜单列表（用于菜单管理界面，按租户套餐过滤）。
     *
     * <p>非租户模式不过滤，等价于 {@link #findList(MenuListQuery)}。
     *
     * @param query 菜单列表查询条件
     * @return 过滤后的菜单响应列表
     */
    public List<MenuResponse> findListByTenant(MenuListQuery query) {
        List<MenuResponse> menus = findList(query);
        // 多租户场景：移除未开通的菜单
        tenantQueryHandler.handleTenantMenu(
                allowedMenuIds -> menus.removeIf(menu -> !allowedMenuIds.contains(menu.getId())));
        return menus;
    }

    /** 获取启用菜单的精简列表（用于角色分配菜单等场景） */
    public List<MenuSimpleResponse> findSimpleList() {
        return menuRepository.findByStatus(CommonStatusEnum.ENABLE.getStatus()).stream()
                .sorted(Comparator.comparing(menu -> menu.getSort() != null ? menu.getSort() : 0))
                .map(this::toSimpleResponse)
                .collect(Collectors.toList());
    }

    /** 根据ID查询菜单 */
    public MenuResponse findById(Long menuId) {
        MenuEntity entity = menuMapper.selectOneById(menuId);
        return entity != null ? menuConverter.toResponse(entity) : null;
    }

    private MenuSimpleResponse toSimpleResponse(
            io.adana.infinite.system.domain.model.aggregate.Menu menu) {
        return MenuSimpleResponse.builder()
                .id(menu.getMenuId().getValue())
                .name(menu.getName())
                .parentId(menu.getParentId())
                .type(menu.getType() != null ? menu.getType().getCode() : null)
                .sort(menu.getSort())
                .build();
    }
}
