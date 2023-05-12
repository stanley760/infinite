package io.adana.infinite.common.middleware.zookeeper.exception;

import io.adana.infinite.common.dependencies.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.dependencies.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 */
@Getter
@AllArgsConstructor
public enum ZookeeperException implements ResultCode {
    /**
     * path not be empty.
     */
    NODE_PATH_NOT_BE_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "path must not be empty."),

    /**
     * data not be null
     */
    DATA_NOT_BE_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "data must not be null"),

    /**
     *
     */
    ;


    private final int code;

    private final String msg;
}
