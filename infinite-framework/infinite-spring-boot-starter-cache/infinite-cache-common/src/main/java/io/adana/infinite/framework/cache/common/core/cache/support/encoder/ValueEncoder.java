package io.adana.infinite.framework.cache.common.core.cache.support.encoder;

import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 10:21
 * @version: 1.0
 */
public interface ValueEncoder extends Function<Object, byte[]> {
    /**
     * 是否使用唯一标识号
     */
    boolean useIdentityNumber();
}