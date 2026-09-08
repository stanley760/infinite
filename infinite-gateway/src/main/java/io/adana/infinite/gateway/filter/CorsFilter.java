package io.adana.infinite.gateway.filter;

import io.adana.infinite.gateway.config.CorsProperties;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Gateway 统一 CORS 出口过滤器
 *
 * <p>Gateway 是所有服务的唯一流量入口，跨域响应头仅在 Gateway 层生成一次， 下游服务不再注册任何 CORS 组件，避免响应头重复。
 *
 * <p>安全策略：仅当请求 Origin 命中白名单（{@code infinite.gateway.cors.allowed-origins}） 时才回显 Origin
 * 并输出跨域头；白名单为空不启用 CORS；含 "*" 放行任意来源（仅限开发环境）。 未命中白名单的预检请求直接 403，实际请求不输出跨域头（浏览器侧拦截）。
 *
 * <p>细节：
 *
 * <ul>
 *   <li>回显请求的 {@code Origin} 而非通配符 {@code *}——浏览器规范禁止 {@code *} 与 {@code
 *       Access-Control-Allow-Credentials: true} 组合使用
 *   <li>凭据请求下浏览器不会展开 {@code Access-Control-Allow-Headers: *}，因此回显预检请求头
 *   <li>无论是否命中白名单均输出 {@code Vary: Origin}，避免中间缓存串用跨域头
 * </ul>
 *
 * @author stanley
 * @version v1.1
 * @date 2026/09/08
 */
@Component
public class CorsFilter implements WebFilter {

    private static final String MAX_AGE = "3600";

    private static final String ORIGIN_WILDCARD = "*";

    private final CorsProperties corsProperties;

    public CorsFilter(CorsProperties corsProperties) {
        this.corsProperties = corsProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpResponse response = exchange.getResponse();
        HttpHeaders headers = response.getHeaders();
        String origin = exchange.getRequest().getHeaders().getOrigin();

        if (origin != null) {
            // 无论是否放行都声明 Vary: Origin，防止中间缓存把跨域头串用给其他 Origin
            headers.add(HttpHeaders.VARY, HttpHeaders.ORIGIN);

            if (isAllowed(origin)) {
                // 回显 Origin，配合 Allow-Credentials 使用（通配符 * 不被浏览器允许）
                headers.set(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
                headers.set(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
                headers.set(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, "*");
                // 回显预检请求申请的头，避免凭据请求下 * 不生效的问题
                String requestHeaders =
                        exchange.getRequest()
                                .getHeaders()
                                .getFirst(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS);
                headers.set(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
                        requestHeaders != null ? requestHeaders : "*");
                headers.set(HttpHeaders.ACCESS_CONTROL_MAX_AGE, MAX_AGE);
            }
        }

        // 预检请求短路：白名单内直接 200，白名单外 403，均不路由到下游服务
        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
            response.setStatusCode(isAllowed(origin) ? HttpStatus.OK : HttpStatus.FORBIDDEN);
            return Mono.empty();
        }

        return chain.filter(exchange);
    }

    /** Origin 是否命中白名单（精确匹配；"*" 表示任意来源，仅限开发环境） */
    private boolean isAllowed(String origin) {
        List<String> allowedOrigins = corsProperties.getAllowedOrigins();
        if (origin == null || allowedOrigins == null || allowedOrigins.isEmpty()) {
            return false;
        }
        return allowedOrigins.contains(ORIGIN_WILDCARD) || allowedOrigins.contains(origin);
    }
}
