package io.adana.infinite.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilter;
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
 * @author stanley
 * @version v1.0
 * @description cors-original factory
 * @date 2023/10/29 17:27
 **/
@Component
public class CorsFilter implements WebFilter {

    private static final String ALL = "*";

    private static final String MAX_AGE = "3600L";

    /**
     * cors original filter
     *
     * @param exchange configurations
     * @return {@link GatewayFilter}
     * @author stanley
     * @date 2023/10/29 17:29:13
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpResponse response = exchange.getResponse();
        HttpHeaders headers = response.getHeaders();

        headers.add(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALL);
        headers.add(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, ALL);
        headers.add(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, ALL);

        headers.add(HttpHeaders.ACCESS_CONTROL_MAX_AGE, MAX_AGE);

        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
            response.setStatusCode(HttpStatus.OK);
            return Mono.empty();
        }

        return chain.filter(exchange);
    }
}
