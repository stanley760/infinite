package io.adana.infinite.framework.zookeeper.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 */
@Getter
@AllArgsConstructor
public enum ZookeeperException implements ResultCode {
    /** path not be empty. */
    NODE_PATH_NOT_BE_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR, "path must not be empty."),

    /** data not be null */
    DATA_NOT_BE_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR, "data must not be null"),
    ;

    private final int code;

    private final String msg;

    ZookeeperException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
