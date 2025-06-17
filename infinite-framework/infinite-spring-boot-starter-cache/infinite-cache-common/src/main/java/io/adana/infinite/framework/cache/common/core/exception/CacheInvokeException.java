package io.adana.infinite.framework.cache.common.core.exception;

/**
 * @author stanley
 * @description: exception
 * @datetime 2025-05-13 10:32
 * @version: 1.0
 */
public class CacheInvokeException extends CacheException {

    final static String MESSAGE = "it errors on invoking cache";

    public CacheInvokeException(final String message, final Throwable error) {
        super(message == null || message.isBlank() ? message : MESSAGE, error);
    }

    public CacheInvokeException(final Throwable error) {
        super(error);
    }
}
