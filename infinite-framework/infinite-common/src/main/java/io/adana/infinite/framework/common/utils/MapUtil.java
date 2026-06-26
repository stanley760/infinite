package io.adana.infinite.framework.common.utils;

import java.util.Map;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.support.DefaultConversionService;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/02/26 16:28
 */
public class MapUtil {
    private static final ConversionService CONVERSION_SERVICE =
            DefaultConversionService.getSharedInstance();

    public static <T> T get(Map<?, ?> context, Object key, Class<T> type, T defaultValue) {
        if (context == null || key == null) {
            return null;
        }
        Object value = context.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (type.isInstance(value)) {
            return type.cast(value);
        }
        return CONVERSION_SERVICE.convert(value, type);
    }

    public static <T> T get(Map<?, ?> context, Object key, Class<T> type) {
        return get(context, key, type, null);
    }

    public static String getStr(Map<?, ?> context, String key) {
        return get(context, key, String.class);
    }

    public static Long getLong(Map<?, ?> context, String key) {
        return get(context, key, Long.class);
    }

    public static Integer getInt(Map<?, ?> map, Object key) {
        return get(map, key, Integer.class);
    }
}
