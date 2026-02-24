package io.adana.infinite.framework.cache.common.core.exception;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-26 16:36
 * @version: 1.0
 */
public class CacheException extends RuntimeException {

    public CacheException(String message) {
        super(message);
    }

    public CacheException(Throwable cause) {
        super(cause);
    }

    public CacheException(String message, Throwable cause) {
        super(message, cause);
    }
}
