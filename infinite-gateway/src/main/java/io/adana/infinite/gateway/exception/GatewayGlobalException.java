package io.adana.infinite.gateway.exception;

import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * @author stanley
 * @description Sentinel 限流/熔断统一响应处理
 **/
@Component
public class GatewayGlobalException implements BlockRequestHandler {

    @Override
    public Mono<ServerResponse> handleRequest(ServerWebExchange exchange, Throwable ex) {
        Map<String, Object> data = new HashMap<>();
        data.put("code", 429);
        data.put("msg", "系统繁忙，请稍后再试");

        if (ex instanceof FlowException) {
            data.put("data", "触发限流");
        } else if (ex instanceof DegradeException) {
            data.put("data", "触发降级");
        }
        return ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(data);
    }
}
