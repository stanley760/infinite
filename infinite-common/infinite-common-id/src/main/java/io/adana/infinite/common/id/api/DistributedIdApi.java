package io.adana.infinite.common.id.api;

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
    BaseResponse<String> getId(String key);


}
