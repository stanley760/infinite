package io.adana.infinite.framework.common.domain.enums;

import io.adana.infinite.framework.common.domain.consts.CommonBizConstant;

/**
 * @author vega-yang
 * @description 统一返回接口状态代码
 * @date 2020-07-22 01:09
 */
public enum ResultCodeEnum {
    // ============== system ===============
    REQUEST_PARAM_ERROR(CommonBizConstant.PARAM_INVALID_CODE, "parameters error"),

    REQUEST_REPEATE_ERROR(CommonBizConstant.REQUEST_REPEAT_CODE, "request repeat, try it again"),
    RESOURCE_FORBIDDEN(CommonBizConstant.RESOURCE_FORBIDDEN_CODE, "access denied "),
    RESULT_NOT_FOUND(CommonBizConstant.NOT_FOUND_CODE, "not found"),
    SYSTEM_ERROR(CommonBizConstant.SERVER_ERROR_CODE, "service error"),
    RESULT_OK(CommonBizConstant.SERVER_SUCCESS_CODE, "success"),
    RESULT_EXIST(CommonBizConstant.RESULT_EXIST_CODE, "the recode exists"),
    RESULT_OPERATE_FREQUENTLY(
            CommonBizConstant.OPERATE_FREQUENTLY_CODE, "the operation is frequent"),
    // ============== service ===============

    // ============== file ===============
    FILE_UPLOAD_NOT_EMPTY(CommonBizConstant.PARAM_INVALID_CODE, "the file is empty"),
    FILE_UPLOAD_ERROR(CommonBizConstant.SERVER_ERROR_CODE, "the file errors"),
    // ============== user ==================
    LOGIN_PARAMS_ERROR(
            CommonBizConstant.PARAM_INVALID_CODE,
            "params errors in which login.For detail,look the api doc"),
    LOGIN_ERROR(CommonBizConstant.SERVER_ERROR_CODE, "the sign-on service errors"),
    LOGIN_CAPTCHA(CommonBizConstant.SERVER_ERROR_CODE, "the verification code errors"),
    USER_NOT_FOUND(CommonBizConstant.PARAM_INVALID_CODE, "the user is not existed"),
    USER_LOCKED(CommonBizConstant.SERVER_ERROR_CODE, "the account is locked"),
    ;
    private final int code;
    private final String msg;

    ResultCodeEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return this.code;
    }

    public String getMsg() {
        return this.msg;
    }
}
