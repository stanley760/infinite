package io.adana.infinite.framework.common.exception;


import io.adana.infinite.dependencies.domain.enums.ResultCodeEnum;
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
public enum CommonBizException implements io.adana.infinite.dependencies.exception.ResultCode {
    /**
     * 用户登陆/权限控制 --- 该用户不存在
     */
    USER_INFO_NOT_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "该用户不存在"),

    /**
     * token验证 --- 无效token数据
     */
    TOKEN_ILLEGAL_IS_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "无效token"),

    /**
     * 传入参数验证 ---  一般参数为空/null的情况
     */
    PARAMS_NOT_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "传入参数错误"),
    ;


    private final int code;

    private final String msg;
}
