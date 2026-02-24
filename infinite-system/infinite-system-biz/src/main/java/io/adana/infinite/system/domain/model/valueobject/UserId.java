package io.adana.infinite.system.domain.model.valueobject;

import lombok.Getter;

import java.util.Objects;

/**
 * 用户ID值对象
 * <p>
 * 用户唯一标识，由分布式ID生成器生成，不可变
 * </p>
 */
@Getter
public class UserId {

    private final Long value;

    public UserId(Long value) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("UserId must be a positive number");
        }
        this.value = value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserId userId = (UserId) o;
        return Objects.equals(value, userId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return "UserId{" + "value=" + value + '}';
    }
}
