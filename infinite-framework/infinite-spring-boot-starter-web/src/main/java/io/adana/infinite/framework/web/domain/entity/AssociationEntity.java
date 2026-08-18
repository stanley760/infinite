package io.adana.infinite.framework.web.domain.entity;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 关联实体基类
 *
 * <p>用于多对多关联关系（UserRole、RoleMenu、RolePermission）， 统一封装 assignedTime 和基于组合键的 equals/hashCode 逻辑。
 *
 * <p>子类仅需实现 {@link #keyComponents()} 返回组合键组件数组。
 *
 * @author stanley
 */
public abstract class AssociationEntity {

    private final LocalDateTime assignedTime;

    protected AssociationEntity() {
        this.assignedTime = LocalDateTime.now();
    }

    protected AssociationEntity(LocalDateTime assignedTime) {
        this.assignedTime = assignedTime;
    }

    public LocalDateTime getAssignedTime() {
        return assignedTime;
    }

    /**
     * 返回组合键组件，用于 equals/hashCode 计算
     *
     * @return 组合键组件数组
     */
    protected abstract Object[] keyComponents();

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AssociationEntity that = (AssociationEntity) o;
        return Objects.deepEquals(this.keyComponents(), that.keyComponents());
    }

    @Override
    public int hashCode() {
        return Objects.hash(keyComponents());
    }
}
