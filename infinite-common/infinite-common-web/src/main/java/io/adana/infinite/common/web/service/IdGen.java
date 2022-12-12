package io.adana.infinite.common.web.service;


import io.adana.infinite.common.web.exception.BaseResponse;

public interface IdGen {
    /**
     *
     * @param key
     * @return
     */
    BaseResponse<Object> get(String key);

    /**
     * 初始化
     * @return
     */
    boolean init();
}
