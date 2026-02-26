package io.adana.infinite.system.domain.exception;

import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 权限领域异常 todo 需要统一code编码，修改web的编码范围
 * <p>
 * 定义权限相关的业务异常
 * </p>
 */
@Getter
@AllArgsConstructor
public enum PermissionDomainException implements ResultCode {

    /**
     * 权限不存在
     */
    PERMISSION_NOT_FOUND(1001, "权限不存在"),

    /**
     * 权限编码已存在
     */
    PERMISSION_CODE_EXISTS(1002, "权限编码已存在"),

    /**
     * 权限被使用中，不能删除
     */
    PERMISSION_IN_USE(1003, "权限被使用中，不能删除"),

    /**
     * 权限被角色引用，不能删除
     */
    PERMISSION_REFERENCED_BY_ROLE(1004, "权限被角色引用，不能删除"),

    /**
     * 权限拒绝访问
     */
    PERMISSION_DENIED(1005, "权限拒绝访问"),

    /**
     * 权限参数错误
     */
    PERMISSION_PARAM_ERROR(1006, "权限参数错误"),

    /**
     * 系统权限不能修改
     */
    SYSTEM_PERMISSION_CANNOT_MODIFY(1007, "系统权限不能修改"),

    /**
     * 系统权限不能删除
     */
    SYSTEM_PERMISSION_CANNOT_DELETE(1008, "系统权限不能删除");

    private final int code;

    private final String msg;


}
