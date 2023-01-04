package io.adana.infinite.common.id.exception;

import io.adana.infinite.common.web.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.web.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 */
@Getter
@AllArgsConstructor
public enum IdGenerationException implements ResultCode {

    /**
     * 初始化失败
     */
    ID_GENERATOR_INIT_ERROR(ResultCodeEnum.RESULT_ERROR.getCode(), "Snowflake Id Gen is not init successfully."),

    /**
     * 初始化时间戳检查错误
     */
    INIT_TIMESTAMP_CHECK_ERROR(ResultCodeEnum.RESULT_ERROR.getCode(), "init timestamp check error,forever node timestamp gt this node time"),

    /**
     * 配置文件必须开启snowflake模式
     */
    SNOWFLAKE_MODE_ENABLE_ERROR(ResultCodeEnum.RESULT_ERROR.getCode(), "the config must be enabled the mode of snowflake."),

    /**
     * workerid
     */
    WORKER_ID_VALUE_RANGE_OUTSIDE(ResultCodeEnum.RESULT_ERROR.getCode(), "workerID must be between >= 0 and <= 1023"),

    /**
     * twepoch must be less than the currentTime.
     */
    TWEPOCH_BEHIND_CURRENT_TIME(ResultCodeEnum.RESULT_ERROR.getCode(), "Snowflake not support twepoch bigger than currentTime"),

    /**
     * key must not be empty.
     */
    KEY_NOT_BE_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "key must not be empty."),
    ;

    private final int code;

    private final String msg;
}
