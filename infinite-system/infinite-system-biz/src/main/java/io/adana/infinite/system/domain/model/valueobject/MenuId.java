package io.adana.infinite.system.domain.model.valueobject;

import java.util.Objects;

/**
 * 菜单ID值对象
 * <p>
 * 封装菜单ID，确保类型安全和业务语义
 * </p>
 */
public class MenuId {

    private final Long value;

    public MenuId(Long value) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("MenuId must be positive");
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
        MenuId menuId = (MenuId) o;
        return Objects.equals(value, menuId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return "MenuId{" + value + '}';
    }
}
