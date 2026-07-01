package io.adana.infinite.system.domain.model.entity;

import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 用户部门关联实体
 *
 * <p>属于用户聚合内部，不能被外部直接访问 只能通过聚合根User进行操作
 *
 * @author stanley
 */
@Getter
public class UserDepartment extends AssociationEntity {

    private final Long userId;
    private final Long deptId;
    private final Boolean isPrimary;

    public UserDepartment(Long userId, Long deptId, Boolean isPrimary) {
        super();
        if (userId == null || deptId == null) {
            throw new IllegalArgumentException("UserId and DeptId cannot be null");
        }
        this.userId = userId;
        this.deptId = deptId;
        this.isPrimary = isPrimary != null ? isPrimary : false;
    }

    public UserDepartment(Long userId, Long deptId, Boolean isPrimary, LocalDateTime assignedTime) {
        super(assignedTime);
        this.userId = userId;
        this.deptId = deptId;
        this.isPrimary = isPrimary != null ? isPrimary : false;
    }

    @Override
    protected Object[] keyComponents() {
        return new Object[]{userId, deptId};
    }

    @Override
    public String toString() {
        return "UserDepartment{userId=" + userId + ", deptId=" + deptId
                + ", isPrimary=" + isPrimary + ", assignedTime=" + getAssignedTime() + '}';
    }
}
