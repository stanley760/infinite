package io.adana.infinite.common.id.api;

import io.adana.infinite.common.dependencies.exception.BaseResponse;

import java.util.List;

/**
 * @author sakura
 * @date 2022/12/12 15:56
 */
public interface DistributedIdApi {

    /**
     * 生成单个不带前缀的id
     *
     * @param key 键名
     * @return {@link BaseResponse}
     */
    BaseResponse<String> getNextId(String key);

    /**
     * 批量生成多个不带前缀的id列表
     *
     * @param key   键名
     * @param count 个数
     * @return {@link BaseResponse}
     */
    BaseResponse<List<String>> getNextId(String key, Long count);

    /**
     * 根据输入的键名获取id
     *
     * @param prefix 前缀
     * @param key    键名
     * @return {@link BaseResponse}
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
    BaseResponse<List<String>> getNextId(String prefix, String key, Long count);
}
