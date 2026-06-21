package io.adana.infinite.gateway.filter;

import io.adana.infinite.gateway.config.IgnoreProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 白名单过滤器。
 * <p>
 * 匹配白名单的请求，在 exchange 属性中标记为已放行，
 * 后续认证过滤器可据此跳过认证逻辑。
 * <p>
 * 执行顺序：在认证过滤器之前（order = -1000）
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WhiteUrlFilter implements GlobalFilter, Ordered {

    /**
     * exchange 属性键：白名单放行标记
     */
    public static final String WHITE_LIST_PASSED = "whiteListPassed";

    private final IgnoreProperties ignoreProperties;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isWhiteUrl(path)) {
            log.debug("[白名单] 请求放行: {}", path);
            exchange.getAttributes().put(WHITE_LIST_PASSED, true);
        }

        return chain.filter(exchange);
    }

    /**
     * 判断请求路径是否匹配白名单。
     */
    private boolean isWhiteUrl(String path) {
        List<String> whiteUrls = ignoreProperties.getWhiteUrl();
        if (whiteUrls == null || whiteUrls.isEmpty()) {
            return false;
        }

        for (String pattern : whiteUrls) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 高优先级，确保在认证过滤器之前执行。
     */
    @Override
    public int getOrder() {
        return -1000;
    }
}
