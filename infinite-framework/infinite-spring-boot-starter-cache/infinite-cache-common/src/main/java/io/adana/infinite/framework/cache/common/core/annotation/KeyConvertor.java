package io.adana.infinite.framework.cache.common.core.annotation;

import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 16:50
 * @version: 1.0
 */
public interface KeyConvertor extends Function<Object, Object> {
    String NONE = "NONE";

    String FASTJSON = "FASTJSON";

    /**
     * @since 2.6.5
     */
    String JACKSON = "JACKSON";

    /**
     * @since 2.7
     */
    String FASTJSON2 = "FASTJSON2";
}