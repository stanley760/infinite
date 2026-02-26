package io.adana.infinite.system.domain.model.valueobject;

import java.util.Objects;

/**
 * 权限ID值对象
 * <p>
 * 封装权限ID，确保类型安全和业务语义
 * </p>
 */
public class PermissionId {

    private final Long value;

    public PermissionId(Long value) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("PermissionId must be positive");
        }
        this.value = value;
    }

    public Long getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PermissionId permissionId = (PermissionId) o;
        return Objects.equals(value, permissionId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return "PermissionId{" + value + '}';
    }
}
