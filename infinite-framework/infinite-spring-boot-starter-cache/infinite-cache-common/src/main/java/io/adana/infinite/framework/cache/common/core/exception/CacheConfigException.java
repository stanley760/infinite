package io.adana.infinite.framework.cache.common.core.exception;

/**
 * @author stanley
 */
public class CacheConfigException extends CacheException {
    final static String MESSAGE = "it errors on config of cache";

    public CacheConfigException(String message) {
        super(message == null || message.isBlank() ? message : MESSAGE);
    }

    public CacheConfigException(String message, Throwable cause) {
        super(message == null || message.isBlank() ? message : MESSAGE, cause);
    }
}
