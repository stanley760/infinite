package io.adana.infinite.common.id.exception;

import io.adana.infinite.common.dependencies.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.dependencies.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 */
@Getter
@AllArgsConstructor
public enum DistributedIdException implements ResultCode {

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

    /**
     * fail to generate the id.
     */
    ID_GENERATION_ERROR(ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "it was some errors within generating id"),

    /**
     * fail to generate id through the segment.
     */
    GENERATE_ID_ERROR_FROM_SEGEMENT(ResultCodeEnum.RESULT_ERROR.getCode(), "fail to generate id through the segment"),

    /**
     * fail to make a parent directory.
     */
    MAKE_PARENT_DIRECTORY_ERROR(ResultCodeEnum.RESULT_ERROR.getCode(), "fail to make a parent directory."),

    /**
     * build a data about endpoint errors.
     */
    BUILD_DATA_TO_UPLOAD_FAILED(ResultCodeEnum.RESULT_ERROR.getCode(), "fail to build a data about endPoint."),

    /**
     * load workerId from file errors.
     */
    LOAD_WORKER_ID_FROM_FILE_FAILED(ResultCodeEnum.RESULT_ERROR.getCode(), "fail to load workerId from the file."),

    /**
     * fail to get the special children node
     */
    LOAD_CHILDREN_NODES_FAILED(ResultCodeEnum.RESULT_ERROR.getCode(), "fail to get the special children node."),

    /**
     * 获取curatorframework bean 对象为空
     */
    CURATORFRAMEWORK_NOT_BE_NULL(ResultCodeEnum.RESULT_ERROR.getCode(), "get the bean of curatorFramework must not be null");


    private final int code;

    private final String msg;
}
