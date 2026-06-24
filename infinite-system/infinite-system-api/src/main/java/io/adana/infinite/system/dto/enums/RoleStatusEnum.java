package io.adana.infinite.system.dto.enums;

import java.util.Arrays;
import lombok.Getter;

/**
 * 角色状态枚举
 *
 * <p>定义角色的各种状态及其业务含义
 */
@Getter
public enum RoleStatusEnum {

    /** 禁用状态 - 角色被禁用，不生效 */
    DISABLED(0, "禁用"),

    /** 启用状态 - 角色正常，可以使用 */
    ENABLED(1, "启用");

    private final int code;
    private final String description;

    RoleStatusEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据状态码获取角色状态枚举
     *
     * @param code 状态码
     * @return 角色状态枚举
     */
    public static RoleStatusEnum fromCode(int code) {
        return Arrays.stream(RoleStatusEnum.values())
                .filter(status -> status.code == code)
                .findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Invalid role status code: " + code));
    }
}
