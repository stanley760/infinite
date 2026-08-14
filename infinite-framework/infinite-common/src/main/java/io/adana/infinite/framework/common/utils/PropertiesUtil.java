package io.adana.infinite.framework.common.utils;

import java.util.Map;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-13 14:23
 */
public class PropertiesUtil {

    private PropertiesUtil() {}

    public static String getStringProperty(
            Map<String, Object> props, String key, String defaultValue) {
        Object value = props.get(key);
        return value instanceof String s && !s.isBlank() ? s : defaultValue;
    }

    public static int getIntProperty(Map<String, Object> props, String key, int defaultValue) {
        Object value = props.get(key);
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException ignored) {
            }
        }
        return defaultValue;
    }
}
