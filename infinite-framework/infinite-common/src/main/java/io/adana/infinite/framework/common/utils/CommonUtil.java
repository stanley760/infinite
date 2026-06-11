package io.adana.infinite.framework.common.utils;

import io.adana.infinite.framework.common.exception.ServerException;
import org.apache.commons.lang3.StringUtils;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.springframework.util.ObjectUtils.isArray;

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

    public static String getUuid() {
        return UUID.randomUUID().toString().replace("-", StringUtils.EMPTY);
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
            throw new ServerException(message);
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

    public static boolean isEmpty(Object array) {
        if (array != null) {
            if (isArray(array)) {
                return 0 == Array.getLength(array);
            }
            return false;
        }
        return true;
    }

}
