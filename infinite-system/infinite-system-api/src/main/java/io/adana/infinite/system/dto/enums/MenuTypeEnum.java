package io.adana.infinite.system.dto.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 菜单类型枚举
 * <p>
 * 定义系统中菜单的各种类型及其业务含义
 * </p>
 */
@Getter
public enum MenuTypeEnum {

    /**
     * 目录 - 顶级菜单，包含子菜单
     */
    DIRECTORY(0, "目录"),

    /**
     * 菜单 - 可点击跳转的菜单项
     */
    MENU(1, "菜单"),

    /**
     * 按钮 - 页面功能按钮，对应具体权限
     */
    BUTTON(2, "按钮");

    private final int code;
    private final String description;

    MenuTypeEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据类型码获取菜单类型枚举
     *
     * @param code 类型码
     * @return 菜单类型枚举
     */
    public static MenuTypeEnum fromCode(int code) {
        return Arrays.stream(values())
            .filter(type -> type.code == code)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Invalid menu type code: " + code));
    }
}
