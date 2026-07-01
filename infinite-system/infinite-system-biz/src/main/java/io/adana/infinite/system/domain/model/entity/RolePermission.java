package io.adana.infinite.system.domain.model.entity;

import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 角色权限关联实体
 *
 * <p>属于角色聚合内部，不能被外部直接访问 只能通过聚合根Role进行操作
 *
 * @author stanley
 */
@Getter
public class RolePermission extends AssociationEntity {

    private final Long roleId;
    private final Long permissionId;

    /**
     * 创建新的角色权限关联
     *
     * @param roleId 角色ID
     * @param permissionId 权限ID
     */
    public RolePermission(Long roleId, Long permissionId) {
        super();
        if (roleId == null || permissionId == null) {
            throw new IllegalArgumentException("RoleId and PermissionId cannot be null");
        }
        this.roleId = roleId;
        this.permissionId = permissionId;
    }

    /**
     * 用于从数据库恢复角色权限关联
     *
     * @param roleId 角色ID
     * @param permissionId 权限ID
     * @param assignedTime 分配时间
     */
    public RolePermission(Long roleId, Long permissionId, LocalDateTime assignedTime) {
        super(assignedTime);
        this.roleId = roleId;
        this.permissionId = permissionId;
    }

    @Override
    protected Object[] keyComponents() {
        return new Object[]{roleId, permissionId};
    }

    @Override
    public String toString() {
        return "RolePermission{roleId=" + roleId + ", permissionId=" + permissionId
                + ", assignedTime=" + getAssignedTime() + '}';
    }
}
