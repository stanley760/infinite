package io.adana.infinite.framework.web.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 */
@Getter
@AllArgsConstructor
public enum IdempotentException implements ResultCode {
    IMPLEMENTATION_NOT_NULL(
            ResultCodeEnum.RESULT_NOT_FOUND,
            "the implementation class of idempotent must not be null");

    private final int code;

    private final String msg;

    IdempotentException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
