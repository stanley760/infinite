package io.adana.infinite.framework.cache.common.core.exception;

import com.fasterxml.jackson.core.JsonProcessingException;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-09 17:11
 * @version: 1.0
 */
public class CacheEncodeException extends CacheException {
    final static String MESSAGE = "it errors on encoding of cache";

    public CacheEncodeException(String message, JsonProcessingException e) {
        super(message == null || message.isBlank() ? message : MESSAGE);
    }
}
