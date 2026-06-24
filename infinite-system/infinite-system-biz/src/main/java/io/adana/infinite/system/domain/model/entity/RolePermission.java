package io.adana.infinite.system.domain.model.entity;

import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Getter;

/**
 * 角色权限关联实体
 *
 * <p>属于角色聚合内部，不能被外部直接访问 只能通过聚合根Role进行操作
 */
@Getter
public class RolePermission {

    private final Long roleId;
    private final Long permissionId;
    private final LocalDateTime assignedTime;

    /**
     * 创建新的角色权限关联
     *
     * @param roleId 角色ID
     * @param permissionId 权限ID
     */
    public RolePermission(Long roleId, Long permissionId) {
        if (roleId == null || permissionId == null) {
            throw new IllegalArgumentException("RoleId and PermissionId cannot be null");
        }
        this.roleId = roleId;
        this.permissionId = permissionId;
        this.assignedTime = LocalDateTime.now();
    }

    /**
     * 用于从数据库恢复角色权限关联
     *
     * @param roleId 角色ID
     * @param permissionId 权限ID
     * @param assignedTime 分配时间
     */
    public RolePermission(Long roleId, Long permissionId, LocalDateTime assignedTime) {
        this.roleId = roleId;
        this.permissionId = permissionId;
        this.assignedTime = assignedTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RolePermission that = (RolePermission) o;
        return Objects.equals(roleId, that.roleId)
                && Objects.equals(permissionId, that.permissionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roleId, permissionId);
    }

    @Override
    public String toString() {
        return "RolePermission{"
                + "roleId="
                + roleId
                + ", permissionId="
                + permissionId
                + ", assignedTime="
                + assignedTime
                + '}';
    }
}
