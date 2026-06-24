package io.adana.infinite.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.BaseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Gateway 全局异常处理器。
 *
 * <p>处理 Gateway 路由过程中所有未捕获的异常（404、超时、内部错误等）， 统一转换为 {@link BaseResponse} JSON 格式返回给前端。
 *
 * <p>注意：Sentinel 限流/熔断异常由 {@link GatewayGlobalException} 处理，不在本类范围内。
 *
 * @author stanley
 */
@Component
@Order(-1)
@Slf4j
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        // 响应已提交，无法修改，直接传递异常
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        // 根据异常类型构造响应
        BaseResponse<?> result = resolveResult(exchange, ex);

        // 设置响应头和状态码
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.setStatusCode(mapHttpStatus(result.getCode()));

        // 写入 JSON
        return writeJson(response, result);
    }

    /** 根据异常类型解析为统一的 BaseResponse。 */
    private BaseResponse<?> resolveResult(ServerWebExchange exchange, Throwable ex) {
        ServerHttpRequest request = exchange.getRequest();

        // 1. ResponseStatusException — Gateway 路由异常（404、503 等）
        if (ex instanceof ResponseStatusException rse) {
            log.error(
                    "[Gateway异常][uri({}/{}) 状态码({}) 原因({})]",
                    request.getURI(),
                    request.getMethod(),
                    rse.getStatusCode(),
                    rse.getReason(),
                    ex);
            return BaseResponse.error(rse.getStatusCode().value(), rse.getReason());
        }

        // 2. 兜底 — 所有其他异常
        log.error("[Gateway异常][uri({}/{}) 未预期异常]", request.getURI(), request.getMethod(), ex);
        return BaseResponse.error(ResultCodeEnum.SYSTEM_ERROR);
    }

    /**
     * 将业务码映射为 HTTP 状态码。
     *
     * <p>保留原始 HTTP 语义：404 → 404，503 → 503，其余统一 500。
     */
    private HttpStatus mapHttpStatus(int code) {
        // ResponseStatusException 的 code 就是 HTTP 状态码
        if (code >= 400 && code < 600) {
            try {
                return HttpStatus.valueOf(code);
            } catch (IllegalArgumentException ignored) {
                // 非 standard HTTP status，降级为 500
            }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    /** 将 BaseResponse 序列化为 JSON 并写入响应体。 */
    private Mono<Void> writeJson(ServerHttpResponse response, BaseResponse<?> result) {
        try {
            byte[] bytes = OBJECT_MAPPER.writeValueAsBytes(result);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            log.error("[Gateway异常] JSON 序列化失败", e);
            return Mono.error(e);
        }
    }
}
