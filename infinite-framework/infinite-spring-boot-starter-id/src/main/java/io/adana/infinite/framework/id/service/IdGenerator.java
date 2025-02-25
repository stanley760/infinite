package io.adana.infinite.framework.id.service;


import io.adana.infinite.framework.common.exception.BaseResponse;

import java.util.List;

/**
 * @author sakura
 * @date 2023-05-13 20:00
 */
public interface IdGenerator {
    /**
     * 根据key生成对应的id
     *
     * @param prefix 前缀
     * @param key    键名
     * @return {@link BaseResponse<String>}
     */
    BaseResponse<String> getNextId(String prefix, String key);

    /**
     * 根据键名和指定数量批量生成id
     *
     * @param prefix 前缀
     * @param key    键名
     * @param count  数量
     * @return {@link java.util.List}
     */
    BaseResponse<List<String>> getNextId(String prefix, String key, int count);
}
