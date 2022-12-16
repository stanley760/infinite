package io.adana.infinite.common.web.api;

import io.adana.infinite.common.web.exception.BaseResponse;

/**
 * @author sakura
 * @date 2022/12/12 15:56
 */
public interface DistributedIdApi {

    /**
     * 根据输入的键名获取id
     *
     * @param key 键名
     * @return {@link BaseResponse}
     */
    BaseResponse<Object> getId(String key);


}
