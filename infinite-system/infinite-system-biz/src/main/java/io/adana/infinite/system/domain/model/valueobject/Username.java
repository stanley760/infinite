package io.adana.infinite.system.domain.model.valueobject;

import lombok.Getter;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 用户名值对象
 * <p>
 * 用户名验证规则：
 * - 长度：3-20个字符
 * - 格式：只能包含字母、数字、下划线、中文
 * - 唯一性：在系统内必须唯一
 * </p>
 */
@Getter
public class Username {

    private static final Pattern USERNAME_PATTERN =
        Pattern.compile("^[a-zA-Z0-9_\\u4e00-\\u9fa5]{3,20}$");

    private final String value;

    public Username(String value) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("Username cannot be null or empty");
        }
        if (!isValid(value)) {
            throw new IllegalArgumentException(
                "Username must be 3-20 characters and contain only letters, numbers, underscores, or Chinese characters"
            );
        }
        this.value = value;
    }

    private static boolean isValid(String username) {
        return USERNAME_PATTERN.matcher(username).matches();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Username username = (Username) o;
        return Objects.equals(value, username.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        // 不直接输出值，保护隐私
        return "Username{" + "value=***" + '}';
    }
}
