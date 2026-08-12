package io.adana.infinite.dtp.util;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JSON 工具类，基于 Jackson（Spring Boot 默认引入）。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public final class JsonUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonUtils() {
    }

    /**
     * 对象序列化为 JSON 字符串。
     *
     * @param obj 对象
     * @return JSON 字符串
     */
    public static String toJson(Object obj) {
        try {
            return MAPPER.writeValueAsString(obj);
        } catch (Exception e) {
            throw new RuntimeException("serialize json failed", e);
        }
    }
}
