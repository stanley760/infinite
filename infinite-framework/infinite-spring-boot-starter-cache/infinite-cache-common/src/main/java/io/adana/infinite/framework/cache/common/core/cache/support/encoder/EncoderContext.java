package io.adana.infinite.framework.cache.common.core.cache.support.encoder;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 16:20
 * @version: 1.0
 */
public interface EncoderContext {

    /**
     * 获取编码器使用的资源对象
     */
    <T> T getResource(Class<T> resourceType);

    /**
     * 设置编码器使用的资源对象
     */
    <T> void setResource(Class<T> resourceType, T resource);
}
