package io.adana.infinite.framework.msg.rocketmq.Utils;

import java.util.UUID;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/12/05 00:20
 **/
public class TraceIdUtil {

    private TraceIdUtil() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * 获取traceId
     *
     * @return {@link java.lang.String}
     */
    public static String getTraceId() {
        return UUID.randomUUID().toString().toUpperCase();
    }


}
