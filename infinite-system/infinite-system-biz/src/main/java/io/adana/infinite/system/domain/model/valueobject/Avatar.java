package io.adana.infinite.system.domain.model.valueobject;

import lombok.Getter;

import java.util.Objects;

/**
 * 头像值对象
 * <p>
 * 用户头像URL，可为空
 * </p>
 * @author stanley
 */
@Getter
public class Avatar {

    private final String value;

    public Avatar(String value) {
        // 允许为空（用户未设置头像）
        this.value = value;
    }

    public boolean isEmpty() {
        return value == null || value.isEmpty();
    }

    public boolean hasValue() {
        return !isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Avatar avatar = (Avatar) o;
        return Objects.equals(value, avatar.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return isEmpty() ? "Avatar{empty}" : "Avatar{value='***'}";
    }
}
