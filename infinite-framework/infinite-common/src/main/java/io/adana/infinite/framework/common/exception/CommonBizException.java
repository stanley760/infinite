package io.adana.infinite.framework.common.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 * @descprition
 * @function CommonBizException
 * @date 2022/7/18 07:03
 */
@Getter
@AllArgsConstructor
public enum CommonBizException implements ResultCode {
    /** 用户登陆/权限控制 --- 该用户不存在 */
    USER_INFO_NOT_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "该用户不存在"),

    /** token验证 --- 无效token数据 */
    TOKEN_ILLEGAL_IS_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR, "无效token"),

    /** 传入参数验证 --- 一般参数为空/null的情况 */
    PARAMS_NOT_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "传入参数错误"),

    CONFIG_ERROR(ResultCodeEnum.RESULT_NOT_FOUND, "配置参数错误"),
    ;

    private final int code;

    private final String msg;

    CommonBizException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
