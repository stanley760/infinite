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

    /**
     * zk 客户端未被启动
     */
    CURATOR_INSTANCE_NOT_STARTED(CommonBzConstant.SERVER_ERROR_CODE, "zookeeper client实例对象在获取锁前未被开启"),

    /**
     * distributedLockProperties对象不能为空
     */
    PROPERITIES_NOT_BE_NULL(CommonBzConstant.SERVER_ERROR_CODE, "配置信息不允许为空, 检查配置文件是否存在,并被注入spring中"),

    /**
     * 加锁失败,检查加锁过程
     */
    ACQUIRE_LOCK_FAILURE(CommonBzConstant.SERVER_ERROR_CODE, "acquire the lock failed, and check itself."),

    /**
     * 释放锁失败，检查释放锁
     */
    RELEASE_LOCK_FAILURE(CommonBzConstant.SERVER_ERROR_CODE, "release the lock failed, and check itself."),

    /**
     * 获取锁超时时间必须大于0
     */
    ACQUIRE_TIMEOUT_NOT_BE_LEAST_ZERO(CommonBzConstant.PARAM_INVALID_CODE, "acquire timeout must not be least than zero."),

    /**
     * 锁过期时间必须大于等于-1
     */
    EXPIRE_MUST_BE_LARGE_THAN_MINUS_TWO(CommonBzConstant.PARAM_INVALID_CODE, "expiration date must be large than minus one."),

    /**
     * 重试次数不能为负数
     */
    RETRY_TIMES_NOT_BE_LEAST_ZERO(CommonBzConstant.PARAM_INVALID_CODE, "retryTimes must not be a negative value."),

    RETRY_TIMEOUT_NOT_BE_LEAST_ZERO(CommonBzConstant.PARAM_INVALID_CODE, ""),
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
