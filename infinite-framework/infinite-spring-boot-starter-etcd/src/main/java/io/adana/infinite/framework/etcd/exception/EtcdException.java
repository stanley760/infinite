package io.adana.infinite.framework.etcd.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * etcd exception
 *
 * @author sakura
 * @date 2024-02-11
 */
@Getter
@AllArgsConstructor
public enum EtcdException implements ResultCode {
    CLIENT_NOT_BE_NULL(ResultCodeEnum.REQUEST_PARAM_ERROR, "etcd client cannot be null"),
    NODE_PATH_NOT_BE_EMPTY(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "node path cannot be empty"),
    DATA_NOT_BE_EMPTY(ResultCodeEnum.REQUEST_PARAM_ERROR, "data cannot be empty"),
    CONNECT_FAILED(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "failed to connect to etcd server"),
    CREATE_NODE_FAILED(ResultCodeEnum.REQUEST_PARAM_ERROR, "failed to create etcd node"),
    GET_DATA_FAILED(ResultCodeEnum.REQUEST_PARAM_ERROR, "failed to get data from etcd"),
    SET_DATA_FAILED(ResultCodeEnum.REQUEST_PARAM_ERROR, "failed to set data to etcd"),
    DELETE_NODE_FAILED(ResultCodeEnum.REQUEST_PARAM_ERROR, "failed to delete etcd node"),
    TRANSACTION_FAILED(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "etcd transaction operation failed"),
    LEASE_FAILED(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "failed to create or maintain lease"),
    SEQUENCE_GENERATION_FAILED(
            ResultCodeEnum.REQUEST_PARAM_ERROR, "failed to generate sequential key");

    private final int code;

    private final String msg;

    EtcdException(ResultCodeEnum resultCode, String msg) {
        this.code = resultCode.getCode();
        this.msg = msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg();
    }
}
