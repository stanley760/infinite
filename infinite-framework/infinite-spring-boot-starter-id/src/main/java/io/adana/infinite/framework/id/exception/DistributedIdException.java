package io.adana.infinite.framework.id.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 */
@Getter
@AllArgsConstructor
public enum DistributedIdException implements ResultCode {

    /** 初始化失败 */
    ID_GENERATOR_INIT_ERROR(
            ResultCodeEnum.SYSTEM_ERROR, "Snowflake Id Gen is not init successfully."),

    /** 初始化时间戳检查错误 */
    INIT_TIMESTAMP_CHECK_ERROR(
            ResultCodeEnum.SYSTEM_ERROR,
            "init timestamp check error,forever node timestamp gt this node time"),

    /** 配置文件必须开启snowflake模式 */
    SNOWFLAKE_MODE_ENABLE_ERROR(
            ResultCodeEnum.SYSTEM_ERROR,
            "the config must be enabled the mode of snowflake."),

    /** workerid */
    WORKER_ID_VALUE_RANGE_OUTSIDE(
            ResultCodeEnum.SYSTEM_ERROR, "workerID must be between >= 0 and <= 1023"),

    /** twepoch must be less than the currentTime. */
    TWEPOCH_BEHIND_CURRENT_TIME(
            ResultCodeEnum.SYSTEM_ERROR,
            "Snowflake not support twepoch bigger than currentTime"),

    /** key must not be empty. */
    KEY_NOT_BE_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR, "key must not be empty."),

    /** fail to generate the id. */
    ID_GENERATION_ERROR(
            ResultCodeEnum.REQUEST_PARAM_ERROR,
            "it was some errors within generating id"),

    /** fail to generate id through the segment. */
    GENERATE_ID_ERROR_FROM_SEGEMENT(
            ResultCodeEnum.SYSTEM_ERROR, "fail to generate id through the segment"),

    /** fail to make a parent directory. */
    MAKE_PARENT_DIRECTORY_ERROR(
            ResultCodeEnum.SYSTEM_ERROR, "fail to make a parent directory."),

    /** build a data about endpoint errors. */
    BUILD_DATA_TO_UPLOAD_FAILED(
            ResultCodeEnum.SYSTEM_ERROR, "fail to build a data about endPoint."),

    /** load workerId from file errors. */
    LOAD_WORKER_ID_FROM_FILE_FAILED(
            ResultCodeEnum.SYSTEM_ERROR, "fail to load workerId from the file."),

    /** fail to get the special children node */
    LOAD_CHILDREN_NODES_FAILED(
            ResultCodeEnum.SYSTEM_ERROR, "fail to get the special children node."),

    /** 获取curatorframework bean 对象为空 */
    CURATOR_FRAMEWORK_NOT_BE_NULL(
            ResultCodeEnum.SYSTEM_ERROR,
            "get the bean of curatorFramework must not be null"),

    /** Segment mode must be enabled in configuration */
    SEGMENT_MODE_ENABLE_ERROR(
            ResultCodeEnum.SYSTEM_ERROR,
            "Segment mode must be enabled in configuration (leaf.segment.enable=true)"),

    /** Batch size out of range */
    BATCH_SIZE_OUT_OF_RANGE(
            ResultCodeEnum.REQUEST_PARAM_ERROR,
            "Batch count must be between 1 and 10000"),

    /** Invalid prefix format */
    INVALID_PREFIX(
            ResultCodeEnum.REQUEST_PARAM_ERROR,
            "Prefix must contain only alphanumeric characters, hyphens, and underscores"),

    /** Segment buffer exhausted */
    SEGMENT_BUFFER_EXHAUSTED(
            ResultCodeEnum.SYSTEM_ERROR, "Segment buffer exhausted, please retry"),

    /** Database allocation failed */
    DATABASE_ALLOCATION_FAILED(
            ResultCodeEnum.SYSTEM_ERROR, "Failed to allocate segment from database"),

    /** Segment overflow */
    SEGMENT_OVERFLOW(ResultCodeEnum.SYSTEM_ERROR, "Segment overflow exception"),

    /** Failed to reclaim expired worker nodes */
    RECLAIM_EXPIRED_NODE_FAILED(
            ResultCodeEnum.SYSTEM_ERROR, "Failed to reclaim expired worker node");

    private final int code;

    private final String msg;

    DistributedIdException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
