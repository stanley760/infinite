package io.adana.infinite.framework.cache.common.core.exception;

/**
 * @author stanley
 */
public class CacheConfigException extends CacheException {
    final static String message = "缓存配置错误";

    public CacheConfigException(String message) {
        super(message);
    }

    public CacheConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
