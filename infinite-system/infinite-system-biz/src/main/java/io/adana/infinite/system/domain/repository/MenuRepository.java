package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.aggregate.Menu;
import io.adana.infinite.system.domain.model.valueobject.MenuId;

import java.util.List;
import java.util.Optional;

/**
 * 菜单仓储接口
 * <p>
 * 定义菜单聚合根的持久化操作
 * </p>
 */
public interface MenuRepository {

    /**
     * 保存菜单
     *
     * @param menu 菜单聚合根
     * @return 保存后的菜单
     */
    Menu save(Menu menu);

    /**
     * 根据ID查找菜单
     *
     * @param menuId 菜单ID
     * @return 菜单聚合根
     */
    Optional<Menu> findById(MenuId menuId);

    /**
     * 查找所有根菜单
     *
     * @return 根菜单列表
     */
    List<Menu> findRootMenus();

    /**
     * 根据父菜单ID查找子菜单
     *
     * @param parentId 父菜单ID
     * @return 子菜单列表
     */
    List<Menu> findByParentId(Long parentId);

    /**
     * 构建菜单树
     *
     * @return 菜单树
     */
    List<Menu> buildMenuTree();

    /**
     * 根据用户ID构建菜单树
     *
     * @param userId 用户ID
     * @return 菜单树
     */
    List<Menu> buildMenuTreeByUserId(Long userId);

    /**
     * 根据角色ID构建菜单树
     *
     * @param roleIds 角色ID列表
     * @return 菜单树
     */
    List<Menu> buildMenuTreeByRoleIds(List<Long> roleIds);

    /**
     * 根据ID列表查询菜单
     *
     * @param menuIds 菜单ID列表
     * @return 菜单列表
     */
    List<Menu> findByIds(List<Long> menuIds);

    /**
     * 删除菜单（物理删除）
     *
     * @param menu 菜单聚合根
     */
    void delete(Menu menu);

    /**
     * 批量删除菜单
     *
     * @param menus 菜单列表
     */
    void deleteBatch(List<Menu> menus);

    /**
     * 统计菜单总数
     *
     * @return 菜单总数
     */
    long count();
}
