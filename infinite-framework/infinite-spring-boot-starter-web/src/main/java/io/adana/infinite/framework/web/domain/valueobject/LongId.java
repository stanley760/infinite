package io.adana.infinite.framework.web.domain.valueobject;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * 通用 Long 型 ID 值对象基类
 *
 * <p>所有领域 ID 类型（UserId、RoleId、MenuId、PermissionId）继承此类， 统一封装正数校验、equals/hashCode/toString
 * 逻辑，消除重复代码。
 *
 * @author stanley
 */
public abstract class LongId implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    private final Long value;

    protected LongId(Long value) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(
                    this.getClass().getSimpleName() + " must be a positive number");
        }
        this.value = value;
    }

    public Long getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        LongId that = (LongId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return this.getClass().getSimpleName() + "{" + value + '}';
    }
}
