package io.adana.infinite.system.domain.model.valueobject;

import java.util.Objects;

/**
 * 角色ID值对象
 * <p>
 * 封装角色ID，确保类型安全和业务语义
 * </p>
 */
public class RoleId {

    private final Long value;

    public RoleId(Long value) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("RoleId must be positive");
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
        RoleId roleId = (RoleId) o;
        return Objects.equals(value, roleId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return "RoleId{" + value + '}';
    }
}
