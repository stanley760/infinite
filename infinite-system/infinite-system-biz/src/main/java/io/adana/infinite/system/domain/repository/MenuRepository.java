package io.adana.infinite.system.domain.repository;

import io.adana.infinite.framework.common.exception.AggregateNotFoundException;
import io.adana.infinite.system.domain.model.aggregate.Menu;
import io.adana.infinite.system.domain.model.valueobject.MenuId;
import java.util.List;
import java.util.Optional;

/**
 * 菜单仓储接口
 *
 * <p>定义菜单聚合根的持久化操作
 */
public interface MenuRepository {

    Boolean save(Menu menu);

    Optional<Menu> findById(MenuId menuId);

    List<Menu> findByIds(List<Long> menuIds);

    List<Menu> findByStatus(Integer status);

    List<Menu> findByParentId(Long parentId);

    List<Menu> findAll();

    Boolean delete(Menu menu);

    Boolean deleteByIds(List<Long> ids);

    long count();

    default Menu findOrThrow(MenuId menuId) {
        return findById(menuId)
                .orElseThrow(() -> new AggregateNotFoundException("Menu", menuId.getValue()));
    }
}
