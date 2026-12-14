package io.adana.infinite.system.domain.exception;

import io.adana.infinite.framework.common.exception.ServerException;
import lombok.Getter;

/**
 * 角色领域异常
 *
 * <p>定义角色相关的业务异常
 */
@Getter
public enum RoleDomainException {

    /** 角色不存在 */
    ROLE_NOT_FOUND(2001, "角色不存在"),

    /** 角色编码已存在 */
    ROLE_CODE_EXISTS(2002, "角色编码已存在"),

    /** 角色被用户使用中，不能删除 */
    ROLE_IN_USE(2003, "角色被用户使用中，不能删除"),

    /** 角色层级过深 */
    ROLE_LEVEL_TOO_DEEP(2004, "角色层级过深"),

    /** 角色不能设置自己为父角色 */
    ROLE_CANNOT_SET_SELF_AS_PARENT(2005, "角色不能设置自己为父角色"),

    /** 父角色不存在 */
    PARENT_ROLE_NOT_FOUND(2006, "父角色不存在"),

    /** 角色参数错误 */
    ROLE_PARAM_ERROR(2007, "角色参数错误"),

    /** 系统角色不能修改 */
    SYSTEM_ROLE_CANNOT_MODIFY(2008, "系统角色不能修改"),

    /** 系统角色不能删除 */
    SYSTEM_ROLE_CANNOT_DELETE(2009, "系统角色不能删除"),

    /** 系统角色不能禁用 */
    SYSTEM_ROLE_CANNOT_DISABLE(2010, "系统角色不能禁用"),

    /** 形成循环依赖 */
    CIRCULAR_DEPENDENCY(2011, "形成循环依赖"),

    /** 系统管理员编码保留给系统租户 */
    ROLE_CODE_RESERVED(2012, "角色编码 SUPER_ADMIN 为系统管理员保留，仅系统租户可以创建"),

    /** 系统内置角色只能由系统租户创建 */
    ROLE_TYPE_NOT_ALLOWED(2013, "仅系统租户可以创建系统内置角色");

    private final int code;
    private final String message;

    RoleDomainException(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /** 转换为可直接抛出的服务异常 */
    public ServerException toException() {
        return new ServerException(message, code);
    }
}
