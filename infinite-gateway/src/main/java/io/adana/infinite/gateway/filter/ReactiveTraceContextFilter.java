package io.adana.infinite.gateway.filter;

import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.micrometer.common.util.StringUtils;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;


/**
 * WebFlux (Gateway) 请求日志过滤器。
 * <p>
 * 为每个 Reactive 请求生成/透传 traceId，写入 MDC，
 * 实现 Gateway 的全链路日志追踪。
 *
 * @author stanley
 */
@Component
public class ReactiveTraceContextFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // 从请求头获取上游 traceId
        String traceId = exchange.getRequest().getHeaders().getFirst(TraceConstants.TRACE_ID_HEADER);

        if (StringUtils.isBlank(traceId)) {
            traceId = TraceUtils.getTraceId();
        }

        MDC.put(TraceConstants.TRACE_ID, traceId);

        // 设置响应头
        exchange.getResponse().getHeaders().set(TraceConstants.TRACE_ID_HEADER, traceId);

        return chain.filter(exchange)
                .doFinally(signalType -> MDC.remove(TraceConstants.TRACE_ID));
    }
}
