package io.adana.infinite.common.dependencies.utils;

import cn.hutool.json.JSONUtil;
import io.adana.infinite.common.dependencies.domain.consts.CommonBzConstant;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.exception.ServerException;

import java.util.List;
import java.util.Map;

/**
 * @author sakura
 * @description: the wrapper Object for BaseResponse which convert to the original Object.
 * @datetime 2023-02-21 16:19
 * @version: 1.0
 */
public class Json2ObjectUtil {

    /**
     * 响应内容转指定对象
     *
     * @param response 响应实体参数
     * @param clazz    对应类型类
     * @param <T>      对应类型
     * @return {@link T}
     */
    public static <T> T covert2Object(BaseResponse<?> response, Class<T> clazz) {
        String data = getResponseBody(response);

        boolean jsonFlag = JSONUtil.isTypeJSONObject(data);
        if (jsonFlag) {
            return JSONUtil.toBean(data, clazz);
        } else {
            throw new ServerException("返回json格式错误");
        }
    }

    /**
     * 响应内容转List
     *
     * @param response 响应返回参数
     * @param clazz    返回对应类型
     * @param <T>      对应类型
     * @return {@link List}
     */
    public static <T> List<T> covert2List(BaseResponse<?> response, Class<T> clazz) {
        String data = getResponseBody(response);
        boolean jsonArrayFlag = JSONUtil.isTypeJSONArray(data);

        if (jsonArrayFlag) {
            return JSONUtil.toList(data, clazz);
        } else {
            throw new ServerException("json格式错误");
        }
    }

    /**
     * 响应内容转map格式
     *
     * @param response 响应实体
     * @return {@link Map}
     */
    public static Map covert2Map(BaseResponse<?> response) {
        String body = getResponseBody(response);

        Object data = response.getData();
        boolean jsonFlag = JSONUtil.isTypeJSON(body);
        boolean dataTypeFlag = data instanceof Map || data instanceof Map.Entry;
        if (jsonFlag && dataTypeFlag) {
            return JSONUtil.toBean(body, Map.class);
        } else {
            throw new ServerException("json格式错误");
        }
    }

    /**
     * 响应内容转String类型
     *
     * @param response 请求响应体
     * @return  {@link java.lang.String}
     */
    private static String getResponseBody(BaseResponse<?> response) {
        if (response == null || response.getCode() != CommonBzConstant.SERVER_SUCCESS_CODE) {
            throw new ServerException("请求错误,检查接口数据是否正确");
        }
        return JSONUtil.toJsonStr(response.getData());
    }
}
