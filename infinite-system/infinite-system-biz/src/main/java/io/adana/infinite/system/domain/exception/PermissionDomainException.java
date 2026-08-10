package io.adana.infinite.system.domain.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 权限领域异常
 *
 * <p>定义权限相关的业务异常
 *
 * @author ss
 */
@Getter
@AllArgsConstructor
public enum PermissionDomainException implements ResultCode {

    /** 权限不存在 */
    PERMISSION_NOT_FOUND(ResultCodeEnum.PERMISSION_NOT_FOUND, "权限不存在"),

    /** 权限编码已存在 */
    PERMISSION_CODE_EXISTS(ResultCodeEnum.PERMISSION_CODE_EXISTS, "权限编码已存在"),

    /** 权限被使用中，不能删除 */
    PERMISSION_IN_USE(ResultCodeEnum.PERMISSION_IN_USE, "权限被使用中，不能删除"),

    /** 权限被角色引用，不能删除 */
    PERMISSION_REFERENCED_BY_ROLE(ResultCodeEnum.PERMISSION_REFERENCED_BY_ROLE, "权限被角色引用，不能删除"),

    /** 权限拒绝访问 */
    PERMISSION_DENIED(ResultCodeEnum.PERMISSION_DENIED, "权限拒绝访问"),

    /** 权限参数错误 */
    PERMISSION_PARAM_ERROR(ResultCodeEnum.PERMISSION_PARAM_ERROR, "权限参数错误"),

    /** 系统权限不能修改 */
    SYSTEM_PERMISSION_CANNOT_MODIFY(ResultCodeEnum.SYSTEM_PERMISSION_CANNOT_MODIFY, "系统权限不能修改"),

    /** 系统权限不能删除 */
    SYSTEM_PERMISSION_CANNOT_DELETE(ResultCodeEnum.SYSTEM_PERMISSION_CANNOT_DELETE, "系统权限不能删除");

    private final int code;

    private final String msg;

    PermissionDomainException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
