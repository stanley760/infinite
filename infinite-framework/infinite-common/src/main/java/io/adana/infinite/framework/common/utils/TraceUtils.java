package io.adana.infinite.framework.common.utils;

import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import org.apache.skywalking.apm.toolkit.trace.TraceContext;
import org.slf4j.MDC;

import java.util.UUID;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/12/05 00:20
 **/
public class TraceUtils {

    private TraceUtils() {
    }

    public static String getTraceId() {
        String traceId = getSkyWalkingTraceId();
        if (hasText(traceId)) {
            putMdc(traceId);
            return traceId;
        }

        traceId = MDC.get(TraceConstants.TRACE_ID);
        if (hasText(traceId)) {
            return traceId;
        }

        traceId = newTraceId();
        putMdc(traceId);
        return traceId;
    }

    public static void putMdc(String traceId) {
        if (hasText(traceId)) {
            MDC.put(TraceConstants.TRACE_ID, traceId);
        }
    }

    public static void clearMdc() {
        MDC.remove(TraceConstants.TRACE_ID);
    }

    private static String getSkyWalkingTraceId() {
        try {
            String traceId = TraceContext.traceId();
            if (hasText(traceId) && !TraceConstants.SKYWALKING_NO_TRACE_ID.equals(traceId)) {
                return traceId;
            }
            return null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }


}
