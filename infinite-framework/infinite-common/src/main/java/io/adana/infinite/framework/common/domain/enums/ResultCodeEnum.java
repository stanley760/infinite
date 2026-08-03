package io.adana.infinite.framework.common.domain.enums;

import io.adana.infinite.framework.common.domain.consts.CommonBizConstant;
import lombok.Getter;

/**
 * 统一返回接口状态代码
 *
 * @author vega
 * @date 2020-07-22 01:09
 */
@Getter
public enum ResultCodeEnum {
    //===============permission =================
    PERMISSION_NOT_FOUND(1001, "权限不存在"),

    /** 权限编码已存在 */
    PERMISSION_CODE_EXISTS(1002, "权限编码已存在"),

    /** 权限被使用中，不能删除 */
    PERMISSION_IN_USE(1003, "权限被使用中，不能删除"),

    /** 权限被角色引用，不能删除 */
    PERMISSION_REFERENCED_BY_ROLE(1004, "权限被角色引用，不能删除"),

    /** 权限拒绝访问 */
    PERMISSION_DENIED(1005, "权限拒绝访问"),

    /** 权限参数错误 */
    PERMISSION_PARAM_ERROR(1006, "权限参数错误"),

    /** 系统权限不能修改 */
    SYSTEM_PERMISSION_CANNOT_MODIFY(1007, "系统权限不能修改"),

    /** 系统权限不能删除 */
    SYSTEM_PERMISSION_CANNOT_DELETE(1008, "系统权限不能删除"),

    // ============== file ===============
    FILE_UPLOAD_NOT_EMPTY(1200, "the file is empty"),
    FILE_UPLOAD_ERROR(1201, "the file errors"),
    // ============== user ==================
    LOGIN_PARAMS_ERROR(2000
            ,
            "params errors in which login.For detail,look the api doc"),
    LOGIN_ERROR(2001, "the sign-on service errors"),
    LOGIN_CAPTCHA(2002, "the verification code errors"),
    USER_LOCKED(2003, "the account is locked"),
    USER_NOT_FOUND(2004, "the user is not existed"),
    // ============== system ===============
    REQUEST_PARAM_ERROR(4000, "parameters error"),

    RESOURCE_FORBIDDEN(4003, "access denied "),
    RESULT_NOT_FOUND(4004, "not found"),
    RESULT_OPERATE_FREQUENTLY(4441, "the operation is frequent"),
    SYSTEM_ERROR(9000, "service error"),
    RESULT_EXIST(9990, "the recode exists"),
    REQUEST_REPEATE_ERROR(9999, "request repeat, try it again"),
    RESULT_OK(0, "success"),
    // ============== service ===============


    ;
    private final int code;
    private final String msg;

    ResultCodeEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

}
