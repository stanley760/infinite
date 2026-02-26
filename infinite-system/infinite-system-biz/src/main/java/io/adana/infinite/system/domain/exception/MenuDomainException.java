package io.adana.infinite.system.domain.exception;

import lombok.Getter;

/**
 * 菜单领域异常
 * <p>
 * 定义菜单相关的业务异常
 * </p>
 */
@Getter
public enum MenuDomainException {

    /**
     * 菜单不存在
     */
    MENU_NOT_FOUND(3001, "菜单不存在"),

    /**
     * 菜单名称已存在
     */
    MENU_NAME_EXISTS(3002, "菜单名称已存在"),

    /**
     * 菜单被角色使用中，不能删除
     */
    MENU_IN_USE(3003, "菜单被角色使用中，不能删除"),

    /**
     * 菜单层级过深
     */
    MENU_LEVEL_TOO_DEEP(3004, "菜单层级过深"),

    /**
     * 菜单不能设置自己为父菜单
     */
    MENU_CANNOT_SET_SELF_AS_PARENT(3005, "菜单不能设置自己为父菜单"),

    /**
     * 父菜单不存在
     */
    PARENT_MENU_NOT_FOUND(3006, "父菜单不存在"),

    /**
     * 菜单参数错误
     */
    MENU_PARAM_ERROR(3007, "菜单参数错误"),

    /**
     * 形成循环依赖
     */
    CIRCULAR_DEPENDENCY(3008, "形成循环依赖"),

    /**
     * 菜单类型不匹配
     */
    MENU_TYPE_MISMATCH(3009, "菜单类型不匹配"),

    /**
     * 目录菜单不能有路由
     */
    DIRECTORY_MENU_CANNOT_HAVE_ROUTE(3010, "目录菜单不能有路由"),

    /**
     * 按钮菜单必须有权限标识
     */
    BUTTON_MENU_MUST_HAVE_PERMS(3011, "按钮菜单必须有权限标识");

    private final int code;
    private final String message;

    MenuDomainException(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
