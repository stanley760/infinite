package io.adana.infinite.framework.cache.common.core.cache.support.parser;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.adana.infinite.framework.cache.common.core.exception.CacheEncodeException;

import java.util.function.Function;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/14 23:43
 **/
public class JacksonKeyConvertor implements Function<Object, Object> {
    public static final JacksonKeyConvertor INSTANCE = new JacksonKeyConvertor();

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Object apply(Object originalKey) {
        if (originalKey == null) {
            return null;
        }
        if (originalKey instanceof CharSequence) {
            return originalKey.toString();
        }
        try {
            return objectMapper.writeValueAsString(originalKey);
        } catch (JsonProcessingException e) {
            throw new CacheEncodeException("jackson key convert fail", e);
        }
    }
}
