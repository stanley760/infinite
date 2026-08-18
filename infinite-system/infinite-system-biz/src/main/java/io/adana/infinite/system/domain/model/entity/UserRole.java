package io.adana.infinite.system.domain.model.entity;

import io.adana.infinite.framework.web.domain.entity.AssociationEntity;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 用户角色关联实体
 *
 * <p>属于用户聚合内部，不能被外部直接访问 只能通过聚合根User进行操作
 *
 * @author stanley
 */
@Getter
public class UserRole extends AssociationEntity {

    private final Long userId;
    private final Long roleId;

    /**
     * 创建新的用户角色关联
     *
     * @param userId 用户ID
     * @param roleId 角色ID
     */
    public UserRole(Long userId, Long roleId) {
        super();
        if (userId == null || roleId == null) {
            throw new IllegalArgumentException("UserId and RoleId cannot be null");
        }
        this.userId = userId;
        this.roleId = roleId;
    }

    /**
     * 用于从数据库恢复用户角色关联
     *
     * @param userId 用户ID
     * @param roleId 角色ID
     * @param assignedTime 分配时间
     */
    public UserRole(Long userId, Long roleId, LocalDateTime assignedTime) {
        super(assignedTime);
        this.userId = userId;
        this.roleId = roleId;
    }

    @Override
    protected Object[] keyComponents() {
        return new Object[] {userId, roleId};
    }

    @Override
    public String toString() {
        return "UserRole{userId="
                + userId
                + ", roleId="
                + roleId
                + ", assignedTime="
                + getAssignedTime()
                + '}';
    }
}
