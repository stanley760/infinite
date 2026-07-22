package io.adana.infinite.system.application.query;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.repository.MenuRepository;
import io.adana.infinite.system.dto.query.MenuListQuery;
import io.adana.infinite.system.dto.response.MenuResponse;
import io.adana.infinite.system.dto.response.MenuSimpleResponse;
import io.adana.infinite.system.infrastructure.converter.MenuConverter;
import io.adana.infinite.system.infrastructure.mapper.MenuMapper;
import io.adana.infinite.system.infrastructure.persistence.po.MenuEntity;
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

    /** 获取菜单列表（用于菜单管理界面） */
    public List<MenuResponse> findList(MenuListQuery query) {

        List<MenuEntity> entities = menuMapper.findList(query);
        return entities.stream().map(menuConverter::toResponse).collect(Collectors.toList());
    }

    /** 获取启用菜单的精简列表（用于角色分配菜单等场景） */
    public List<MenuSimpleResponse> findSimpleList() {
        return menuRepository.findByStatus(1).stream()
                .sorted(Comparator.comparing(menu -> menu.getSort() != null ? menu.getSort() : 0))
                .map(this::toSimpleResponse)
                .collect(Collectors.toList());
    }

    /** 根据ID查询菜单 */
    public MenuResponse findById(Long menuId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", menuId).and("del_flag = 0");
        MenuEntity entity = menuMapper.selectOneByQuery(queryWrapper);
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
