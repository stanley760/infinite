package io.adana.infinite.framework.cache.core.exception;

/**
 * @author stanley
 */
public class CacheConfigException extends CacheException {
    static final String MESSAGE = "it errors on config of cache";

    public CacheConfigException(String message) {
        super(message == null || message.isBlank() ? MESSAGE : message);
    }

    public CacheConfigException(String message, Throwable cause) {
        super(message == null || message.isBlank() ? MESSAGE : message, cause);
    }
}
