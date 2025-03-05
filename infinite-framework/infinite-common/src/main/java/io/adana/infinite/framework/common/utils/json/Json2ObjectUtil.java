package io.adana.infinite.framework.common.utils.json;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONValidator;
import io.adana.infinite.framework.common.domain.consts.CommonBizConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import java.util.Map;

/**
 * @author sakura
 * @description: the wrapper Object for BaseResponse which convert to the original Object.
 * @datetime 2023-02-21 16:19
 * @version: 1.0
 */
@Slf4j
@SuppressWarnings("unchecked")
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
        boolean jsonFlag =  checkIsValidJson(data);

        if (jsonFlag) {
            return JSON.parseObject(data, clazz);
        } else {
            return (T) data;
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
        boolean jsonArrayFlag;
        try (JSONValidator validator =  JSONValidator.from(data)){
            JSONValidator.Type type = validator.getType();
            jsonArrayFlag = type == JSONValidator.Type.Array;
        } catch (Exception e) {
            log.error("json格式错误", e);
            jsonArrayFlag = false;
        }

        if (jsonArrayFlag) {
            return JSON.parseArray(data, clazz);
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
    public static Map<Object, Object> covert2Map(BaseResponse<?> response) {
        String body = getResponseBody(response);

        Object data = response.getData();
        boolean jsonFlag =  checkIsValidJson(body);

        boolean dataTypeFlag = data instanceof Map || data instanceof Map.Entry;
        if (jsonFlag && dataTypeFlag) {
            return JSON.parseObject(body, Map.class);
        } else {
            throw new ServerException("json格式错误");
        }
    }

    private static boolean checkIsValidJson(String body) {
        boolean jsonFlag;
        try (JSONValidator validator =  JSONValidator.from(body)){
            JSONValidator.Type type = validator.getType();
            jsonFlag = type == JSONValidator.Type.Object;
        } catch (Exception e) {
            log.error("判断json格式错误", e);
            jsonFlag = false;
        }
        return jsonFlag;
    }

    /**
     * 响应内容转String类型
     *
     * @param response 请求响应体
     * @return {@link java.lang.String}
     */
    private static String getResponseBody(BaseResponse<?> response) {
        if (response == null || response.getCode() != CommonBizConstant.SERVER_SUCCESS_CODE) {
            throw new ServerException("请求错误,检查接口数据是否正确");
        }
        return JSON.toJSONString(response.getData());
    }
}
