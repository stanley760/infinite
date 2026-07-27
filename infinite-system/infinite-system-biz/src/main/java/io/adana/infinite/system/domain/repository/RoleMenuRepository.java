package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.entity.RoleMenu;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 角色菜单关联仓储接口
 *
 * <p>定义角色菜单关联的持久化操作
 */
public interface RoleMenuRepository {

    /**
     * 保存角色菜单关联
     *
     * @param roleMenu 角色菜单关联
     */
    Boolean save(RoleMenu roleMenu);

    /**
     * 批量保存角色菜单关联
     *
     * @param roleMenus 角色菜单关联列表
     */
    Boolean saveBatch(List<RoleMenu> roleMenus);

    /**
     * 根据角色ID查找菜单ID集合
     *
     * @param roleId 角色ID
     * @return 菜单ID集合
     */
    Set<Long> findMenuIdsByRoleId(Long roleId);

    /**
     * 根据角色ID集合查找菜单ID集合
     *
     * @param roleIds 角色ID集合
     * @return 菜单ID集合
     */
    Set<Long> findMenuIdsByRoleIds(Collection<Long> roleIds);

    /**
     * 根据角色ID删除角色菜单关联
     *
     * @param roleId 角色ID
     */
    Boolean deleteByRoleId(Long roleId);

    /**
     * 根据菜单ID删除角色菜单关联
     *
     * @param menuId 菜单ID
     */
    Boolean deleteByMenuId(Long menuId);
}
