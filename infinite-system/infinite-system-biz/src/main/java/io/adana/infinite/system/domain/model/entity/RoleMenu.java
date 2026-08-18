package io.adana.infinite.system.domain.model.entity;

import io.adana.infinite.framework.web.domain.entity.AssociationEntity;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 角色菜单关联实体
 *
 * <p>属于角色聚合内部，不能被外部直接访问 只能通过聚合根Role进行操作
 *
 * @author stanley
 */
@Getter
public class RoleMenu extends AssociationEntity {

    private final Long roleId;
    private final Long menuId;

    /**
     * 创建新的角色菜单关联
     *
     * @param roleId 角色ID
     * @param menuId 菜单ID
     */
    public RoleMenu(Long roleId, Long menuId) {
        super();
        if (roleId == null || menuId == null) {
            throw new IllegalArgumentException("RoleId and MenuId cannot be null");
        }
        this.roleId = roleId;
        this.menuId = menuId;
    }

    /**
     * 用于从数据库恢复角色菜单关联
     *
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @param assignedTime 分配时间
     */
    public RoleMenu(Long roleId, Long menuId, LocalDateTime assignedTime) {
        super(assignedTime);
        this.roleId = roleId;
        this.menuId = menuId;
    }

    @Override
    protected Object[] keyComponents() {
        return new Object[] {roleId, menuId};
    }

    @Override
    public String toString() {
        return "RoleMenu{roleId="
                + roleId
                + ", menuId="
                + menuId
                + ", assignedTime="
                + getAssignedTime()
                + '}';
    }
}
