package io.adana.infinite.framework.common.utils;

import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Context;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * @author stanley
 * @version v1.0
 * @datetime 2025/12/05 00:20
 */
@Slf4j
public class TraceUtils {

    private TraceUtils() {}

    public static String getTraceId() {
        String traceId = getOpenTelemetryTraceId();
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

    private static String getOpenTelemetryTraceId() {
        try {
            Span currentSpan = Span.fromContext(Context.current());
            if (currentSpan != null && currentSpan.getSpanContext().isValid()) {
                String traceId = currentSpan.getSpanContext().getTraceId();
                if (hasText(traceId)) {
                    return traceId;
                }
            }
            return "";
        } catch (Throwable ex) {
            log.error("生成trace id 发生了异常", ex);
            return "";
        }
    }

    private static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
