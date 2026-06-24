package io.adana.infinite.system.domain.model.entity;

import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Getter;

/**
 * 用户部门关联实体
 *
 * <p>属于用户聚合内部，不能被外部直接访问 只能通过聚合根User进行操作
 */
@Getter
public class UserDepartment {

    private final Long userId;
    private final Long deptId;
    private final LocalDateTime assignedTime;
    private Boolean isPrimary;

    /**
     * 创建新的用户部门关联
     *
     * @param userId 用户ID
     * @param deptId 部门ID
     * @param isPrimary 是否为主部门
     */
    public UserDepartment(Long userId, Long deptId, Boolean isPrimary) {
        if (userId == null || deptId == null) {
            throw new IllegalArgumentException("UserId and DeptId cannot be null");
        }
        this.userId = userId;
        this.deptId = deptId;
        this.isPrimary = isPrimary != null ? isPrimary : true;
        this.assignedTime = LocalDateTime.now();
    }

    /** 标记为主部门 */
    public void markAsPrimary() {
        this.isPrimary = true;
    }

    /** 取消主部门标记 */
    public void markAsNonPrimary() {
        this.isPrimary = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserDepartment that = (UserDepartment) o;
        return Objects.equals(userId, that.userId) && Objects.equals(deptId, that.deptId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, deptId);
    }

    @Override
    public String toString() {
        return "UserDepartment{"
                + "userId="
                + userId
                + ", deptId="
                + deptId
                + ", isPrimary="
                + isPrimary
                + ", assignedTime="
                + assignedTime
                + '}';
    }
}
