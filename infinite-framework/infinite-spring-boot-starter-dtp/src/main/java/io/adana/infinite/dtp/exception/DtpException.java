package io.adana.infinite.dtp.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.Getter;

/**
 * @author sakura
 */
@Getter
public enum DtpException implements ResultCode {
    /** 找不到指定类型的阻塞队列 */
    QUEUE_TYPE_NOT_FOUND(
            ResultCodeEnum.RESULT_NOT_FOUND, "Cannot find specified BlockingQueue {0}"),
    ;

    private final int code;

    private final String msg;

    DtpException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
