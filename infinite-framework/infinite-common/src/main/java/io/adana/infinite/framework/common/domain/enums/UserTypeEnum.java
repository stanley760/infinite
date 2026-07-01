package io.adana.infinite.framework.common.domain.enums;

import io.adana.infinite.framework.common.interfaces.ArrayValues;
import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/02/26 15:22
 */
@AllArgsConstructor
@Getter
public enum UserTypeEnum implements ArrayValues<Integer> {
    // 面向 c 端，普通用户
    MEMBER(1, "会员"),
    // 面向 b 端，管理后台
    ADMIN(2, "管理员");

    public static final Integer[] ARRAYS =
            Arrays.stream(values()).map(UserTypeEnum::getValue).toArray(Integer[]::new);

    /** 类型 */
    private final Integer value;

    /** 类型名 */
    private final String name;

    public static UserTypeEnum valueOf(Integer value) {
        return Arrays.stream(UserTypeEnum.values())
                .filter(userType -> userType.getValue().equals(value))
                .findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown UserTypeEnum value: " + value));
    }

    @Override
    public Integer[] array() {
        return ARRAYS;
    }
}
