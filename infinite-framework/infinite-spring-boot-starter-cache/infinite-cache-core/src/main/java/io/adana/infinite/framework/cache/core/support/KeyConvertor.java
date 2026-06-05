package io.adana.infinite.framework.cache.core.support;

import java.util.function.Function;

/**
 * @author stanley
 * @description:
 * @date 2025-05-27 16:50
 * @version 1.0
 */
public interface KeyConvertor extends Function<Object, Object> {

    String NONE = "NONE";

    String FASTJSON = "FASTJSON";

    String JACKSON = "JACKSON";

    String FASTJSON2 = "FASTJSON2";

    Function<Object, Object> NONE_INSTANCE = k -> k;
}
