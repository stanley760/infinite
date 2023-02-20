package io.adana.infinite.common.dependencies.utils;

import cn.hutool.json.JSONUtil;
import io.adana.infinite.common.dependencies.domain.consts.CommonBzConstant;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.exception.ServerException;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * @author sakura
 * @descprition
 * @function CommonUtil
 * @date 2022/7/17 21:51
 */
public class CommonUtil {

    private static final Pattern PATTERN_MOBILE = Pattern.compile("^(?:(?:\\+|00)86)?1(?:(?:3[\\d])|(?:4[5-79])|(?:5[0-35-9])|(?:6[5-7])|(?:7[0-8])|(?:8[\\d])|(?:9[189]))\\d{8}$");


    private CommonUtil() {

    }

    public static String getUUID() {
        return UUID.randomUUID().toString().replaceAll("-", StringUtils.EMPTY);
    }


    /**
     * Validate the params be or not be null which type is collection.
     *
     * @param collection the root interface
     * @param message    the exception message
     * @param <T>        the generic type.
     * @return {@link Collection}
     */
    public static <T> Collection<T> requireCollectionNonEmpty(Collection<T> collection, String message) {
        if (collection == null || collection.isEmpty()) {
            throw new RuntimeException(message);
        }
        return collection;
    }

    /**
     * Valid the mobile is legal or illegal.
     *
     * @param mobile the parameter which is the type of string.
     * @return {@link Boolean}
     */
    public static boolean validMobile(String mobile) {
        return StringUtils.isNotBlank(mobile) && PATTERN_MOBILE.matcher(mobile).matches();
    }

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
        if (jsonFlag && (data instanceof Map || data instanceof Map.Entry)) {
            return JSONUtil.toBean(body, Map.class);
        } else {
            throw new ServerException("json格式错误");
        }
    }

    private static String getResponseBody(BaseResponse<?> response) {
        if (response == null || response.getCode() != CommonBzConstant.SERVER_SUCCESS_CODE) {
            throw new ServerException("请求返回数据错误");
        }
        return JSONUtil.toJsonStr(response.getData());
    }
}
