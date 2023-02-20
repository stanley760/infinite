package io.adana.infinite.common.dependencies.controller;

import io.adana.infinite.common.dependencies.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.dependencies.exception.BaseResponse;

/**
 * @author sakura
 * @version 1.1
 * @date 2021-02-09 11:41
 * @description CommonInfController
 * @Scope
 */
public abstract class InfiniteCommonController<T> {

    protected BaseResponse<T> success() {
        return BaseResponse.success();
    }

    protected BaseResponse<T> success(String msg) {
        return BaseResponse.success(msg, null);
    }

    protected BaseResponse<T> success(T data) {
        return BaseResponse.success(data);
    }

    protected BaseResponse<T> success(ResultCodeEnum rc, T data) {
        return BaseResponse.success(rc, data);
    }


    protected BaseResponse<T> error() {
        return BaseResponse.error();
    }

    protected BaseResponse<T> error(String msg) {
        return BaseResponse.error(msg, null);
    }

    protected BaseResponse<T> error(T data) {
        return BaseResponse.error(data);
    }

    protected BaseResponse<T> error(ResultCodeEnum rc, T data) {
        return BaseResponse.error(rc, data);
    }

    protected BaseResponse<T> error(Exception e) {
        BaseResponse<T> error = error(ResultCodeEnum.RESULT_ERROR, null);
        error.setMsg(String.format("%s: %s", e.getClass().getSimpleName(), e.getLocalizedMessage()));
        return error;
    }
}
