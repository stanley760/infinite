package io.adana.infinite.common.lock.exception;

import io.adana.infinite.common.dependencies.domain.consts.CommonBzConstant;
import io.adana.infinite.common.dependencies.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author sakura
 * @description: all
 * @datetime 2023-03-15 17:30
 * @version: 1.0
 */
@Getter
@AllArgsConstructor
public enum DistributedLockException implements ResultCode {

    /**
     * 获取distributedLock注解为空
     */
    ANNOTATION_VALUE_NOT_EMPTY(CommonBzConstant.SERVER_ERROR_CODE, "获取distributedLock注解为空"),

    /**
     * 获取锁对象实例为空
     */
    INSTANCE_NOT_NULL(CommonBzConstant.PARAM_INVALID_CODE, "获取锁对象实例不存在"),

    CURATOR_INSTANCE_NOT_STARTED(CommonBzConstant.SERVER_ERROR_CODE, "zookeeper client实例对象在获取锁前未被开启"),
    ;


    /**
     * code
     */
    private final int code;

    /**
     * message
     */
    private final String msg;
}
