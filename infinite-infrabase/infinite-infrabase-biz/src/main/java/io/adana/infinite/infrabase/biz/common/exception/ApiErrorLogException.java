package io.adana.infinite.infrabase.biz.common.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author ss
 */

@Getter
@AllArgsConstructor
public enum ApiErrorLogException implements ResultCode {
    API_ERROR_LOG_NOT_FOUND(ResultCodeEnum.RESULT_NOT_FOUND, "API 错误日志不存在"),
    API_ERROR_LOG_PROCESSED(ResultCodeEnum.REQUEST_PARAM_ERROR, "API 错误日志已处理"),
    ;

    private final int code;

    private final String msg;

    ApiErrorLogException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
