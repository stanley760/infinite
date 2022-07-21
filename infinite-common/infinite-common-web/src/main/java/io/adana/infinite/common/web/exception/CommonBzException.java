package io.adana.infinite.common.web.exception;

import io.adana.infinite.common.web.domain.enums.ResultCodeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 * @descprition
 * @function CommonBzException
 * @date 2022/7/18 07:03
 */
@Getter
@AllArgsConstructor
public enum CommonBzException implements ResultCode {

    USER_INFO_NOT_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "该用户不存在"),

    TOKEN_ILLEGAL_IS_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "无效token"),
    ;


    private final int code;

    private final String msg;
}
