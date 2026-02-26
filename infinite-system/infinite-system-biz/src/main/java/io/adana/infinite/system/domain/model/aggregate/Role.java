package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.system.domain.model.entity.RoleMenu;
import io.adana.infinite.system.domain.model.entity.RolePermission;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import io.adana.infinite.system.dto.enums.RoleStatusEnum;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 角色聚合根
 * <p>
 * 角色聚合的核心实体，负责：
 * 1. 维护角色的核心状态和行为
 * 2. 管理角色与菜单、权限的关联关系
 * 3. 支持角色层级和权限继承
 * 4. 保证聚合内数据一致性
 * </p>
 */
@Getter
public class Role {

    // ===== 聚合根标识 =====
    private final Long roleId;

    // ===== 基本属性 =====
    private final String roleCode;
    private String roleName;
    private RoleStatusEnum status;
    private DataScopeEnum dataScope;

    // ===== 层级属性 =====
    private Long parentId;
    private Integer level;

    ;

    // ===== 其他属性 =====
    @Getter
    private Integer sort;
    @Getter
    private String description;
    @Getter
    private Integer isSystem;

    // ===== 审计字段 =====
    @Getter
    private LocalDateTime createTime;
    @Getter
    private Long creatorId;
    @Getter
    private String creatorName;
    @Getter
    private LocalDateTime updateTime;
    @Getter
    private Long updaterId;
    @Getter
    private String updaterName;
    @Getter
    private Integer delFlag;

    // ===== 聚合内实体集合 =====
    private Set<RoleMenu> menus;
    private Set<RolePermission> permissions;

    // ===== 领域事件（临时存储，发布后清空） =====
    private transient List<Object> domainEvents;

    // ===== 私有构造函数 =====
    private Role(Long roleId, String roleCode, String roleName, RoleStatusEnum status, DataScopeEnum dataScope) {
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
        this.createTime = LocalDateTime.now();
        this.delFlag = 0;
        this.domainEvents = new ArrayList<>();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新角色
     *
     * @param roleId      角色ID
     * @param roleCode    角色编码
     * @param roleName    角色名称
     * @param creatorId   创建者ID
     * @param creatorName 创建者名称
     * @return 角色聚合根
     */
    public static Role create(Long roleId, String roleCode, String roleName,
                              Long creatorId, String creatorName) {
        Role role = new Role(roleId, roleCode, roleName, RoleStatusEnum.ENABLED, DataScopeEnum.SELF);
        role.creatorId = creatorId;
        role.creatorName = creatorName;
        role.updaterId = creatorId;
        role.updaterName = creatorName;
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
            this.updateTime = LocalDateTime.now();
        }
    }

    /**
     * 修改状态
     *
     * @param newStatus 新状态
     */
    public void changeStatus(RoleStatusEnum newStatus) {
        if (this.status == newStatus) {
            return;
        }

        // 系统角色不能禁用
        if (this.isSystem == 1 && newStatus == RoleStatusEnum.DISABLED) {
            throw new IllegalStateException("系统角色不能禁用");
        }

        this.status = newStatus;
        this.updateTime = LocalDateTime.now();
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
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 设置父角色
     *
     * @param parentId 父角色ID
     * @param level    层级
     */
    public void setParent(Long parentIdParentId, Integer level) {
        this.parentId = parentIdParentId;
        this.level = level;
        this.updateTime = LocalDateTime.now();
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
            this.updateTime = LocalDateTime.now();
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
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 清空所有菜单
     */
    public void clearMenus() {
        this.menus.clear();
        this.updateTime = LocalDateTime.now();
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
            this.updateTime = LocalDateTime.now();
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

        this.permissions.removeIf(rolePermission -> rolePermission.getPermissionId().equals(permissionId));
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 清空所有权限
     */
    public void clearPermissions() {
        this.permissions.clear();
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 删除角色（逻辑删除）
     *
     * @param deletorId   删除者ID
     * @param deletorName 删除者名称
     */
    public void delete(Long deletorId, String deletorName) {
        // 系统角色不能删除
        if (this.isSystem == 1) {
            throw new IllegalStateException("系统角色不能删除");
        }

        this.delFlag = 1;
        this.updaterId = deletorId;
        this.updaterName = deletorName;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 恢复已删除的角色
     *
     * @param restorerId   恢复者ID
     * @param restorerName 恢复者名称
     */
    public void restore(Long restorerId, String restorerName) {
        this.delFlag = 0;
        this.updaterId = restorerId;
        this.updaterName = restorerName;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 检查角色是否启用
     *
     * @return 是否启用
     */
    public boolean isEnabled() {
        return this.delFlag == 0 && this.status == RoleStatusEnum.ENABLED;
    }

    /**
     * 检查角色是否已删除
     *
     * @return 是否已删除
     */
    public boolean isDeleted() {
        return this.delFlag == 1;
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
        return this.menus.stream()
                .map(RoleMenu::getMenuId)
                .collect(Collectors.toList());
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

    // ===== 领域事件管理 =====

    private void addDomainEvent(Object event) {
        if (this.domainEvents == null) {
            this.domainEvents = new ArrayList<>();
        }
        this.domainEvents.add(event);
    }

    public List<Object> getDomainEvents() {
        return this.domainEvents != null ?
                new ArrayList<>(this.domainEvents) : Collections.emptyList();
    }

    public void clearDomainEvents() {
        if (this.domainEvents != null) {
            this.domainEvents.clear();
        }
    }

    // ===== 用于从数据库恢复对象的设置方法 =====

    public void setMenus(Set<RoleMenu> menuSet) {
        this.menus = menuSet != null ? menuSet : new HashSet<>();
    }

    public void setPermissions(Set<RolePermission> permissionSet) {
        this.permissions = permissionSet != null ? permissionSet : new HashSet<>();
    }
}
