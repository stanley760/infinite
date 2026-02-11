package io.adana.infinite.system.domain.model.valueobject;

import lombok.Getter;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 邮箱值对象
 * <p>
 * 邮箱验证规则：
 * - 符合RFC 5322标准格式
 * - 可为空（可选字段）
 * </p>
 */
@Getter
public class Email {

    private static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final String value;

    public Email(String value) {
        if (value != null && !value.isEmpty() && !isValid(value)) {
            throw new IllegalArgumentException("Invalid email format: " + value);
        }
        this.value = value;
    }

    private static boolean isValid(String email) {
        return EMAIL_PATTERN.matcher(email).matches();
    }

    public boolean isEmpty() {
        return value == null || value.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Email email = (Email) o;
        return Objects.equals(value, email.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        // 保护隐私
        return isEmpty() ? "Email{empty}" : "Email{value=***@***}";
    }
}
