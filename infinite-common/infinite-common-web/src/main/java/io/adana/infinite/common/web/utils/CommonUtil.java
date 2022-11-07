package io.adana.infinite.common.web.utils;

import org.apache.commons.lang.StringUtils;

import java.util.Collection;
import java.util.UUID;

/**
 * @author sakura
 * @descprition
 * @function CommonUtil
 * @date 2022/7/17 21:51
 */
public class CommonUtil {


    private CommonUtil() {

    }

    public static String getUUID() {
        return UUID.randomUUID().toString().replaceAll("-", StringUtils.EMPTY);
    }


    /**
     * Validate the params be or not be null which type is collection.
     * @param collection    the root interface
     * @param message       the exception message
     * @param <T>           the generic type.
     * @return  {@link Collection}
     */
    public static <T> Collection<T>  requireCollectionNonEmpty(Collection<T> collection, String message) {
        if (collection == null || collection.isEmpty()){
            throw new RuntimeException(message);
        }
        return collection;
    }
}
