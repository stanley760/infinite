package io.adana.infinite.system.dto.enums;

import java.util.Arrays;
import lombok.Getter;

/**
 * 权限类型枚举
 *
 * <p>定义系统中权限的各种类型
 */
@Getter
public enum PermissionTypeEnum {

    /** 接口权限 - 对应后端 API 接口的访问权限 */
    API(0, "接口权限"),

    /** 菜单权限 - 对应前端菜单的访问权限 */
    MENU(1, "菜单权限"),

    /** 按钮权限 - 对应前端按钮的操作权限 */
    BUTTON(2, "按钮权限"),

    /** 数据权限 - 对应数据的访问范围权限 */
    DATA(3, "数据权限"),

    /** 字段权限 - 对应字段的可见性和编辑权限 */
    FIELD(4, "字段权限");

    private final int code;
    private final String description;

    PermissionTypeEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据类型码获取权限类型枚举
     *
     * @param code 类型码
     * @return 权限类型枚举
     */
    public static PermissionTypeEnum fromCode(int code) {
        return Arrays.stream(PermissionTypeEnum.values())
                .filter(type -> type.code == code)
                .findFirst()
                .orElseThrow(
                        () ->
                                new IllegalArgumentException(
                                        "Invalid permission type code: " + code));
    }
}
