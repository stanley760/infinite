package io.adana.infinite.common.id.service;


import io.adana.infinite.common.web.exception.BaseResponse;

public interface IdGenerator {
    /**
     * 根据key生成对应的id
     *
     * @param key 键名
     * @return {@link BaseResponse<String>}
     */
    BaseResponse<String> nextId(String key);


}
