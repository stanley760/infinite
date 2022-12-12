package io.adana.infinite.common.web.utils;

import com.alibaba.fastjson.JSON;
import io.adana.infinite.common.web.domain.consts.CommonBzConstant;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.adana.infinite.common.web.exception.ServerException;
import org.apache.commons.lang.StringUtils;

import java.util.Collection;
import java.util.List;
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
     * @return {@link java.lang.Boolean}
     */
    public static boolean validMobile(String mobile) {
        return StringUtils.isNotBlank(mobile) && PATTERN_MOBILE.matcher(mobile).matches();
    }

    public static <T> T covert2Object(BaseResponse<?> response, Class<T> clazz) {
        if (response == null || response.getCode() != CommonBzConstant.SERVER_SUCCESS_CODE) {
            throw new ServerException();
        }
        Object data = response.getData();

        return JSON.parseObject(JSON.toJSONString(data), clazz);
    }
    public static <T> List<T> covert2List(BaseResponse<T> response) {
        // TODO 转list
        return null;
    }
}
