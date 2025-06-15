package io.adana.infinite.framework.cache.common.core.exception;

import com.fasterxml.jackson.core.JsonProcessingException;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-09 17:11
 * @version: 1.0
 */
public class CacheEncodeException extends CacheException {
    final static String message = "缓存编码错误";

    public CacheEncodeException(String message, JsonProcessingException e) {
        super(message);
    }
}
