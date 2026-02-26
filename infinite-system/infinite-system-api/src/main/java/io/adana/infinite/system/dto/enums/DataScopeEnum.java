package io.adana.infinite.system.dto.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 数据权限范围枚举
 * <p>
 * 定义角色对数据的可见范围
 * </p>
 */
@Getter
public enum DataScopeEnum {

    /**
     * 本人可见 - 只能查看自己创建的数据
     */
    SELF(0, "本人可见"),

    /**
     * 本部门及以下数据 - 可以查看本部门及子部门的数据
     */
    DEPT_AND_CHILD(1, "本部门及以下数据"),

    /**
     * 本部门数据 - 只能查看本部门的数据
     */
    DEPT_ONLY(2, "本部门数据"),

    /**
     * 自定义数据 - 可以查看指定部门的数据
     */
    CUSTOM(3, "自定义数据"),

    /**
     * 所有数据 - 可以查看所有数据
     */
    ALL(4, "所有数据");

    private final int code;
    private final String description;

    DataScopeEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据类型码获取数据范围枚举
     *
     * @param code 类型码
     * @return 数据范围枚举
     */
    public static DataScopeEnum fromCode(int code) {
        return Arrays.stream(values())
            .filter(scope -> scope.code == code)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Invalid data scope code: " + code));
    }
}
