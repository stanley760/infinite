package io.adana.infinite.system.dto.enums;

import io.adana.infinite.framework.common.interfaces.ArrayValues;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * @author stanley
 */

@Getter
@AllArgsConstructor
public enum UserStatusOperationEnum implements ArrayValues<Integer> {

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
    LOCKED(2, "锁定"),

    UNLOCK(3, "解锁");

    private final int code;
    private final String description;

    public static final Integer[] ARRAYS = Arrays.stream(values()).map(UserStatusOperationEnum::getCode).toArray(Integer[]::new);

    @Override
    public Integer[] array() {
        return ARRAYS;
    }
}
