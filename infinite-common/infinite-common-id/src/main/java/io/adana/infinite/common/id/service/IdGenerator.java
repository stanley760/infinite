package io.adana.infinite.common.id.service;


import io.adana.infinite.common.web.exception.BaseResponse;

public interface IdGenerator {
    /**
     *
     * @param key
     * @return
     */
    BaseResponse<String> nextId(String key);


}
