package io.adana.infinite.framework.common.log;

import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Web 请求日志过滤器。
 * <p>
 * 为每个 HTTP 请求生成/透传 traceId，写入 MDC，
 * logback 通过 %X{traceId} 自动输出到每条日志，实现全链路追踪。
 * <p>
 * 同时输出 appId 标签，用于 Loki 按服务过滤。
 *
 * @author stanley
 */
public class TraceContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 1. 优先从请求头获取上游传递的 traceId（跨服务透传）
        String traceId = request.getHeader(TraceConstants.TRACE_ID_HEADER);

        if (traceId == null || traceId.isBlank()) {
            // 2. 从 OpenTelemetry 获取或生成新的 traceId
            traceId = TraceUtils.getTraceId();
        }

        // 3. 写入 MDC，logback 自动输出
        MDC.put(TraceConstants.TRACE_ID, traceId);

        // 4. 设置响应头，方便前端/下游获取
        response.setHeader(TraceConstants.TRACE_ID_HEADER, traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(TraceConstants.TRACE_ID);
        }
    }
}
