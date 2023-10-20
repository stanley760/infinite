package io.adana.infinite.common.dependencies.domain.enums;


import io.adana.infinite.common.dependencies.domain.consts.CommonBzConstant;

/**
 * @author vega-yang
 * @description 统一返回接口状态代码
 * @date 2020-07-22 01:09
 */
public enum ResultCodeEnum {
    //============== system ===============
    REQUEST_PARAM_ERROR(CommonBzConstant.PARAM_INVALID_CODE, "parameters error"),

    REQUEST_REPEATE_ERROR(CommonBzConstant.REQUEST_REPEAT_CODE, "request repeat, try it again"),
    RESOURCE_FORBIDDEN(CommonBzConstant.RESOURCE_FORBIDDEN_CODE, "access denied "),
    RESULT_NOT_FOUND(CommonBzConstant.NOT_FOUND_CODE, "not found"),
    RESULT_ERROR(CommonBzConstant.SERVER_ERROR_CODE, "service error"),
    RESULT_OK(CommonBzConstant.SERVER_SUCCESS_CODE, "success"),
    RESULT_EXIST(CommonBzConstant.RESULT_EXIST_CODE, "the recode exists"),
    RESULT_OPERATE_FREQUENTLY(CommonBzConstant.OPERATE_FREQUENTLY_CODE, "the operation is frequent"),
    //============== service ===============

    //============== user ==================
    LOGIN_PARAMS_ERROR(CommonBzConstant.PARAM_INVALID_CODE, "params errors in which login.For detail,look the api doc"),
    LOGIN_ERROR(CommonBzConstant.SERVER_ERROR_CODE, "the sign-on service errors"),
    LOGIN_CAPTCHA(CommonBzConstant.SERVER_ERROR_CODE, "the verification code errors"),
    USER_NOT_FOUND(CommonBzConstant.PARAM_INVALID_CODE, "the user is not existed"),
    USER_LOCKED(CommonBzConstant.SERVER_ERROR_CODE, "the account is locked"),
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
