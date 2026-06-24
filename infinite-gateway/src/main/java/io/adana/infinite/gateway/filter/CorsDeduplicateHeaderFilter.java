package io.adana.infinite.gateway.filter;

import java.util.List;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.NettyWriteResponseFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * CORS 响应头去重过滤器。
 *
 * <p>Gateway 和下游服务都可能添加 CORS 响应头，导致重复。 浏览器遇到重复的 Access-Control-Allow-Origin 等头会拒绝跨域请求，
 * 因此在响应写回客户端之前，对这些头进行去重处理：
 *
 * <ul>
 *   <li>Access-Control-Allow-Origin — 包含 * 时只保留 *，否则取第一个值
 *   <li>Access-Control-Allow-Credentials — 同上
 *   <li>Vary — 保留所有唯一值（distinct）
 * </ul>
 *
 * @author stanley
 */
@Component
public class CorsDeduplicateHeaderFilter implements GlobalFilter, Ordered {

    private static final String WILDCARD = "*";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange)
                .then(
                        Mono.fromRunnable(
                                () -> {
                                    HttpHeaders headers = exchange.getResponse().getHeaders();
                                    deduplicateCorsHeader(
                                            headers, HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
                                    deduplicateCorsHeader(
                                            headers, HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS);
                                    deduplicateVaryHeader(headers);
                                }));
    }

    /**
     * CORS 头去重：包含通配符 * 时只保留 *，否则取第一个值。
     *
     * <p>例如：[*, http://localhost:3000] → [*] [http://a.com, http://b.com] → [http://a.com]
     */
    private void deduplicateCorsHeader(HttpHeaders headers, String headerName) {
        List<String> values = headers.get(headerName);
        if (values == null || values.size() <= 1) {
            return;
        }
        if (values.contains(WILDCARD)) {
            headers.set(headerName, WILDCARD);
        } else {
            headers.set(headerName, values.get(0));
        }
    }

    /**
     * Vary 头去重：保留所有唯一值。
     *
     * <p>例如：[Origin, Origin, Access-Control-Request-Method] → [Origin,
     * Access-Control-Request-Method]
     */
    private void deduplicateVaryHeader(HttpHeaders headers) {
        List<String> values = headers.get(HttpHeaders.VARY);
        if (values == null || values.size() <= 1) {
            return;
        }
        List<String> deduplicated = values.stream().distinct().toList();
        if (deduplicated.size() < values.size()) {
            headers.set(HttpHeaders.VARY, String.join(",", deduplicated));
        }
    }

    /** 在 NettyWriteResponseFilter 之后执行，确保响应头已完整组装。 */
    @Override
    public int getOrder() {
        return NettyWriteResponseFilter.WRITE_RESPONSE_FILTER_ORDER + 1;
    }
}
