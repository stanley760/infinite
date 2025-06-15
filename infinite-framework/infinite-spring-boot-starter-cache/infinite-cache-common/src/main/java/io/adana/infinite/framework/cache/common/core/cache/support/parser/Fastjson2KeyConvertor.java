package io.adana.infinite.framework.cache.common.core.cache.support.parser;

import com.alibaba.fastjson2.JSON;

import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/14 23:42
 **/
public class Fastjson2KeyConvertor implements Function<Object, Object> {

    public static final Fastjson2KeyConvertor INSTANCE = new Fastjson2KeyConvertor();

    @Override
    public Object apply(Object originalKey) {
        if (originalKey == null) {
            return null;
        }
        if (originalKey instanceof String) {
            return originalKey;
        }
        return JSON.toJSONString(originalKey);
    }

}
