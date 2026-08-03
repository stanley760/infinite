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
public enum CommonWebException implements ResultCode {
    /** the bean name must not be empty. */
    GET_BEAN_NAME_ERROR(ResultCodeEnum.SYSTEM_ERROR, "the bean name must not be empty.");

    private final int code;

    private final String msg;

    CommonWebException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
