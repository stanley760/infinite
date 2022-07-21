package io.adana.infinite.common.web.utils;

import org.apache.commons.lang.StringUtils;

import java.util.UUID;

/**
 * @author sakura
 * @descprition
 * @function CommonUtil
 * @date 2022/7/17 21:51
 */
public class CommonUtil {

    public static String getUUID() {
        return UUID.randomUUID().toString().replaceAll("-", StringUtils.EMPTY);
    }
}
