package io.adana.infinite.gateway.factory;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.GatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;

/**
 * @description cors-original factory
 * @author stanley
 * @date 2023/10/29 17:27
 * @version v1.0
 **/
@Component
public class CorsFilterFactory implements GatewayFilterFactory<Object> {

    private static final String ALL = "*";



    /**
     * cors original filter
     * @author stanley
     * @date 2023/10/29 17:29:13
     * @param config configurations
     * @return  {@link GatewayFilter}
     */
    @Override
    public GatewayFilter apply(Object config) {

        return (exchange, chain) -> {
            ServerHttpResponse response = exchange.getResponse();
            HttpHeaders headers = response.getHeaders();

            headers.add(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALL);
            headers.add(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, ALL);
            headers.add(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, ALL);
            headers.add(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600L");

            if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
                response.setStatusCode(HttpStatus.OK);
                return Mono.empty();
            }

            return chain.filter(exchange);
        };
    }

    @Override
    public String name() {
        return "cors";
    }
}
