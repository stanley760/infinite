package io.adana.infinite.system.domain.model.entity;

import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Getter;

/**
 * 用户角色关联实体
 *
 * <p>属于用户聚合内部，不能被外部直接访问 只能通过聚合根User进行操作
 */
@Getter
public class UserRole {

    private final Long userId;
    private final Long roleId;
    private final LocalDateTime assignedTime;

    /**
     * 创建新的用户角色关联
     *
     * @param userId 用户ID
     * @param roleId 角色ID
     */
    public UserRole(Long userId, Long roleId) {
        if (userId == null || roleId == null) {
            throw new IllegalArgumentException("UserId and RoleId cannot be null");
        }
        this.userId = userId;
        this.roleId = roleId;
        this.assignedTime = LocalDateTime.now();
    }

    /**
     * 用于从数据库恢复用户角色关联
     *
     * @param userId 用户ID
     * @param roleId 角色ID
     * @param assignedTime 分配时间
     */
    public UserRole(Long userId, Long roleId, LocalDateTime assignedTime) {
        this.userId = userId;
        this.roleId = roleId;
        this.assignedTime = assignedTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserRole userRole = (UserRole) o;
        return Objects.equals(userId, userRole.userId) && Objects.equals(roleId, userRole.roleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, roleId);
    }

    @Override
    public String toString() {
        return "UserRole{"
                + "userId="
                + userId
                + ", roleId="
                + roleId
                + ", assignedTime="
                + assignedTime
                + '}';
    }
}
