package io.adana.infinite.system.domain.model.entity;

import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Getter;

/**
 * 角色菜单关联实体
 *
 * <p>属于角色聚合内部，不能被外部直接访问 只能通过聚合根Role进行操作
 */
@Getter
public class RoleMenu {

    private final Long roleId;
    private final Long menuId;
    private final LocalDateTime assignedTime;

    /**
     * 创建新的角色菜单关联
     *
     * @param roleId 角色ID
     * @param menuId 菜单ID
     */
    public RoleMenu(Long roleId, Long menuId) {
        if (roleId == null || menuId == null) {
            throw new IllegalArgumentException("RoleId and MenuId cannot be null");
        }
        this.roleId = roleId;
        this.menuId = menuId;
        this.assignedTime = LocalDateTime.now();
    }

    /**
     * 用于从数据库恢复角色菜单关联
     *
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @param assignedTime 分配时间
     */
    public RoleMenu(Long roleId, Long menuId, LocalDateTime assignedTime) {
        this.roleId = roleId;
        this.menuId = menuId;
        this.assignedTime = assignedTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RoleMenu roleMenu = (RoleMenu) o;
        return Objects.equals(roleId, roleMenu.roleId) && Objects.equals(menuId, roleMenu.menuId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roleId, menuId);
    }

    @Override
    public String toString() {
        return "RoleMenu{"
                + "roleId="
                + roleId
                + ", menuId="
                + menuId
                + ", assignedTime="
                + assignedTime
                + '}';
    }
}
