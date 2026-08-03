package io.adana.infinite.infrabase.biz.common.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 访问日志异常类
 *
 * @author stanley
 * @version v1.0
 * @date 2026/08/02 17:14
 */
@Getter
@AllArgsConstructor
public enum ApiAccessLogException implements ResultCode {
    ID_OR_IDS_NOT_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR, "id or ids cannot be empty"),
    ;

    private final int code;

    private final String msg;

    ApiAccessLogException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
