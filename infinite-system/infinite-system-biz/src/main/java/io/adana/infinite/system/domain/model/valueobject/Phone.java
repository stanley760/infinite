package io.adana.infinite.system.domain.model.valueobject;

import lombok.Getter;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 手机号值对象
 * <p>
 * 手机号验证规则：
 * - 大陆手机号格式：1开头，第二位3-9，共11位数字
 * - 可为空（可选字段）
 * </p>
 */
@Getter
public class Phone {

    private static final Pattern PHONE_PATTERN =
        Pattern.compile("^1[3-9]\\d{9}$");

    private final String value;

    public Phone(String value) {
        if (value != null && !value.isEmpty() && !isValid(value)) {
            throw new IllegalArgumentException("Invalid phone format: " + value);
        }
        this.value = value;
    }

    private static boolean isValid(String phone) {
        return PHONE_PATTERN.matcher(phone).matches();
    }

    public boolean isEmpty() {
        return value == null || value.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Phone phone = (Phone) o;
        return Objects.equals(value, phone.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        // 保护隐私
        return isEmpty() ? "Phone{empty}" : "Phone{value=**********}";
    }
}
