package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.domain.model.entity.RoleMenu;
import io.adana.infinite.system.domain.model.entity.RolePermission;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import lombok.Getter;

/**
 * 角色聚合根
 *
 * <p>角色聚合的核心实体，负责： 1. 维护角色的核心状态和行为 2. 管理角色与菜单、权限的关联关系 3. 支持角色层级和权限继承 4. 保证聚合内数据一致性
 *
 * @author stanley
 */
@Getter
public class Role extends AggregateRoot {

    // ===== 聚合根标识 =====
    private final Long roleId;

    // ===== 基本属性 =====
    private final String roleCode;
    private String roleName;
    private CommonStatusEnum status;
    private DataScopeEnum dataScope;

    // ===== 层级属性 =====
    private Long parentId;
    private Integer level;

    // ===== 其他属性 =====
    @Getter private Integer sort;
    @Getter private String description;
    @Getter private Integer isSystem;

    // ===== 聚合内实体集合 =====
    private Set<RoleMenu> menus;
    private Set<RolePermission> permissions;

    // ===== 私有构造函数 =====
    private Role(
            Long roleId,
            String roleCode,
            String roleName,
            CommonStatusEnum status,
            DataScopeEnum dataScope) {
        super();
        this.roleId = roleId;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.status = status;
        this.dataScope = dataScope;
        this.parentId = 0L;
        this.level = 1;
        this.sort = 0;
        this.isSystem = 0;
        this.menus = new HashSet<>();
        this.permissions = new HashSet<>();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新角色
     *
     * @param roleId 角色ID
     * @param roleCode 角色编码
     * @param roleName 角色名称
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 角色聚合根
     */
    public static Role create(
            Long roleId, String roleCode, String roleName, Long creatorId, String creatorName) {
        Role role =
                new Role(roleId, roleCode, roleName, CommonStatusEnum.ENABLE, DataScopeEnum.SELF);
        role.initCreator(creatorId, creatorName);
        return role;
    }

    // ===== 业务行为方法 =====

    /**
     * 修改角色名称
     *
     * @param newName 新名称
     */
    public void changeName(String newName) {
        if (newName != null && !newName.equals(this.roleName)) {
            this.roleName = newName;
            this.setUpdateTime(LocalDateTime.now());
        }
    }

    /**
     * 修改状态
     *
     * @param newStatus 新状态
     */
    public void changeStatus(CommonStatusEnum newStatus) {
        if (this.status == newStatus) {
            return;
        }

        // 系统角色不能禁用
        if (this.isSystem == 1 && newStatus == CommonStatusEnum.DISABLE) {
            throw new IllegalStateException("系统角色不能禁用");
        }

        this.status = newStatus;
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 修改数据权限范围
     *
     * @param newDataScope 新数据范围
     */
    public void changeDataScope(DataScopeEnum newDataScope) {
        if (this.dataScope == newDataScope) {
            return;
        }

        this.dataScope = newDataScope;
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 设置父角色
     *
     * @param parentId 父角色ID
     * @param level 层级
     */
    public void setParent(Long parentId, Integer level) {
        this.parentId = parentId;
        this.level = level;
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 分配菜单
     *
     * @param menuId 菜单ID
     */
    public void assignMenu(Long menuId) {
        if (menuId == null) {
            throw new IllegalArgumentException("MenuId cannot be null");
        }

        RoleMenu roleMenu = new RoleMenu(this.roleId, menuId);
        if (this.menus.add(roleMenu)) {
            this.setUpdateTime(LocalDateTime.now());
        }
    }

    /**
     * 批量分配菜单
     *
     * @param menuIds 菜单ID列表
     */
    public void assignMenus(List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }

        for (Long menuId : menuIds) {
            assignMenu(menuId);
        }
    }

    /**
     * 移除菜单
     *
     * @param menuId 菜单ID
     */
    public void removeMenu(Long menuId) {
        if (menuId == null) {
            return;
        }

        this.menus.removeIf(roleMenu -> roleMenu.getMenuId().equals(menuId));
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 清空所有菜单 */
    public void clearMenus() {
        this.menus.clear();
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 分配权限
     *
     * @param permissionId 权限ID
     */
    public void assignPermission(Long permissionId) {
        if (permissionId == null) {
            throw new IllegalArgumentException("PermissionId cannot be null");
        }

        RolePermission rolePermission = new RolePermission(this.roleId, permissionId);
        if (this.permissions.add(rolePermission)) {
            this.setUpdateTime(LocalDateTime.now());
        }
    }

    /**
     * 批量分配权限
     *
     * @param permissionIds 权限ID列表
     */
    public void assignPermissions(List<Long> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return;
        }

        for (Long permissionId : permissionIds) {
            assignPermission(permissionId);
        }
    }

    /**
     * 移除权限
     *
     * @param permissionId 权限ID
     */
    public void removePermission(Long permissionId) {
        if (permissionId == null) {
            return;
        }

        this.permissions.removeIf(
                rolePermission -> rolePermission.getPermissionId().equals(permissionId));
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 清空所有权限 */
    public void clearPermissions() {
        this.permissions.clear();
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 删除角色（逻辑删除）
     *
     * <p>系统角色不能删除
     *
     * @param deletorId 删除者ID
     * @param deletorName 删除者名称
     */
    @Override
    public void delete(Long deletorId, String deletorName) {
        if (this.isSystem == 1) {
            throw new IllegalStateException("系统角色不能删除");
        }
        super.delete(deletorId, deletorName);
    }

    /**
     * 检查角色是否启用
     *
     * @return 是否启用
     */
    public boolean isEnabled() {
        return this.getDelFlag() == 0 && this.status == CommonStatusEnum.ENABLE;
    }

    /**
     * 检查是否为系统角色
     *
     * @return 是否为系统角色
     */
    public boolean isSystemRole() {
        return this.isSystem == 1;
    }

    /**
     * 获取菜单ID列表
     *
     * @return 菜单ID列表
     */
    public List<Long> getMenuIds() {
        return this.menus.stream().map(RoleMenu::getMenuId).collect(Collectors.toList());
    }

    /**
     * 获取权限ID列表
     *
     * @return 权限ID列表
     */
    public List<Long> getPermissionIds() {
        return this.permissions.stream()
                .map(RolePermission::getPermissionId)
                .collect(Collectors.toList());
    }

    // ===== 用于从数据库恢复对象的设置方法 =====

    public void setMenus(Set<RoleMenu> menuSet) {
        this.menus = menuSet != null ? menuSet : new HashSet<>();
    }

    public void setPermissions(Set<RolePermission> permissionSet) {
        this.permissions = permissionSet != null ? permissionSet : new HashSet<>();
    }
}
