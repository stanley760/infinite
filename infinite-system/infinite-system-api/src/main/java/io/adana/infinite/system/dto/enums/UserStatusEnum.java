package io.adana.infinite.system.dto.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 用户状态值对象
 * <p>
 * 定义用户的各种状态及其业务含义
 * </p>
 * @author stanley
 */
@Getter
public enum UserStatusEnum {

    /**
     * 禁用状态 - 用户被禁用，无法登录和使用系统
     */
    DISABLED(0, "禁用"),

    /**
     * 启用状态 - 用户正常，可以登录和使用系统
     */
    ENABLED(1, "启用"),

    /**
     * 锁定状态 - 用户被锁定，通常因为多次登录失败等安全原因
     */
    LOCKED(2, "锁定");

    private final int code;
    private final String description;

    UserStatusEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据状态码获取用户状态枚举
     *
     * @param code 状态码
     * @return 用户状态枚举
     */
    public static UserStatusEnum fromCode(int code) {
        return Arrays.stream(values())
            .filter(status -> status.code == code)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Invalid user status code: " + code));
    }

    /**
     * 判断用户是否可以登录
     * <p>
     * 只有启用状态的用户可以登录
     * </p>
     *
     * @return 是否可以登录
     */
    public boolean canLogin() {
        return this == ENABLED;
    }

    /**
     * 判断是否可以变更状态
     * <p>
     * 锁定状态的用户需要先解锁才能变更到其他状态
     * </p>
     *
     * @return 是否可以变更状态
     */
    public boolean canChangeStatus() {
        return this != LOCKED;
    }

    @Override
    public String toString() {
        return "UserStatus{" +
            "code=" + code +
            ", description='" + description + '\'' +
            '}';
    }
}
