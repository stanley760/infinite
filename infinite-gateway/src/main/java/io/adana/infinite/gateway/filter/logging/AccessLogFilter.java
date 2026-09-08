package io.adana.infinite.gateway.filter.logging;

import static io.adana.infinite.framework.common.utils.LocalDateTimeUtil.NORM_DATETIME_MS_FORMATTER;

import com.alibaba.nacos.common.utils.StringUtils;
import io.adana.infinite.framework.common.utils.LocalDateTimeUtil;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.gateway.config.AccessLogProperties;
import io.adana.infinite.gateway.utils.SecurityFrameworkUtil;
import io.adana.infinite.gateway.utils.WebFrameworkUtil;
import jakarta.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.factory.rewrite.CachedBodyOutputMessage;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyRequestBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.support.BodyInserterContext;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ReactiveHttpOutputMessage;
import org.springframework.http.codec.CodecConfigurer;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 网关的访问日志过滤器
 *
 * @author ss
 */
@Slf4j
@Component
public class AccessLogFilter implements GlobalFilter, Ordered {

    @Resource private CodecConfigurer codecConfigurer;

    @Resource private AccessLogProperties accessLogProperties;

    /**
     * 打印日志
     *
     * <p>敏感信息（password/token/secret/captcha 等 body 字段、authorization/cookie/login-user 等头） 始终脱敏；body
     * 按 max-body-length 截断。
     *
     * @param gatewayLog 网关日志
     */
    private void writeAccessLog(AccessLog gatewayLog) {

        try {
            Map<String, Object> values = new LinkedHashMap<>(16);
            values.put("traceId", gatewayLog.getTraceId());
            values.put("userId", gatewayLog.getUserId());
            values.put("userType", gatewayLog.getUserType());
            values.put(
                    "routeId",
                    gatewayLog.getRoute() != null ? gatewayLog.getRoute().getId() : null);
            values.put("schema", gatewayLog.getSchema());

            values.put("requestUrl", gatewayLog.getRequestUrl());
            values.put(
                    "queryParams",
                    AccessLogSanitizer.sanitizeQueryParams(gatewayLog.getQueryParams()));
            values.put(
                    "requestBody",
                    AccessLogSanitizer.sanitizeBody(
                            gatewayLog.getRequestBody(), accessLogProperties.getMaxBodyLength()));
            values.put(
                    "requestHeaders",
                    JacksonUtil.toJsonString(
                            AccessLogSanitizer.sanitizeHeaders(gatewayLog.getRequestHeaders())));
            values.put("userIp", gatewayLog.getUserIp());

            values.put(
                    "responseBody",
                    AccessLogSanitizer.sanitizeBody(
                            gatewayLog.getResponseBody(), accessLogProperties.getMaxBodyLength()));
            values.put(
                    "responseHeaders",
                    gatewayLog.getResponseHeaders() != null
                            ? JacksonUtil.toJsonString(
                                    AccessLogSanitizer.sanitizeHeaders(
                                            gatewayLog.getResponseHeaders()))
                            : null);
            values.put("httpStatus", gatewayLog.getHttpStatus());
            values.put(
                    "startTime",
                    LocalDateTimeUtil.format(
                            gatewayLog.getStartTime(), NORM_DATETIME_MS_FORMATTER));
            values.put(
                    "endTime",
                    LocalDateTimeUtil.format(gatewayLog.getEndTime(), NORM_DATETIME_MS_FORMATTER));
            values.put(
                    "duration",
                    gatewayLog.getDuration() != null ? gatewayLog.getDuration() + " ms" : null);
            log.info("[writeAccessLog][网关日志：{}]", JacksonUtil.toJsonString(values));
        } catch (Exception e) {
            log.error("[writeAccessLog][打印网关日志时，发生异常]", e);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 将 Request 中可以直接获取到的参数，设置到网关日志
        ServerHttpRequest request = exchange.getRequest();
        AccessLog gatewayLog = new AccessLog();
        gatewayLog.setTraceId(TraceUtils.getTraceId());
        gatewayLog.setRoute(WebFrameworkUtil.getGatewayRoute(exchange));
        gatewayLog.setSchema(request.getURI().getScheme());
        gatewayLog.setRequestMethod(request.getMethod().name());
        gatewayLog.setRequestUrl(request.getURI().getRawPath());
        gatewayLog.setQueryParams(request.getQueryParams());
        gatewayLog.setRequestHeaders(request.getHeaders());
        gatewayLog.setStartTime(LocalDateTime.now());
        gatewayLog.setUserIp(WebFrameworkUtil.getClientIpAddr(exchange));

        // 继续 filter 过滤
        MediaType mediaType = request.getHeaders().getContentType();
        // 适合 JSON 和 Form 提交的请求；开关关闭或 content-length 超上限时不缓存请求体（防内存放大）
        long contentLength = request.getHeaders().getContentLength();
        boolean cacheableBody =
                accessLogProperties.isIncludeRequestBody()
                        && contentLength <= accessLogProperties.getBodyCacheLimit();
        if (cacheableBody
                && (MediaType.APPLICATION_FORM_URLENCODED.isCompatibleWith(mediaType)
                        || MediaType.APPLICATION_JSON.isCompatibleWith(mediaType))) {
            return filterWithRequestBody(exchange, chain, gatewayLog);
        }
        return filterWithoutRequestBody(exchange, chain, gatewayLog);
    }

    private Mono<Void> filterWithoutRequestBody(
            ServerWebExchange exchange, GatewayFilterChain chain, AccessLog accessLog) {
        // 包装 Response，用于记录 Response Body
        ServerHttpResponseDecorator decoratedResponse = recordResponseLog(exchange, accessLog);

        return chain.filter(exchange.mutate().response(decoratedResponse).build())
                .doFinally(signalType -> writeAccessLog(accessLog));
    }

    /**
     * 参考 {@link ModifyRequestBodyGatewayFilterFactory} 实现
     *
     * <p>差别主要在于使用 modifiedBody 来读取 Request Body 数据
     */
    private Mono<Void> filterWithRequestBody(
            ServerWebExchange exchange, GatewayFilterChain chain, AccessLog gatewayLog) {
        // 设置 Request Body 读取时，设置到网关日志
        // 此处 codecConfigurer.getReaders() 的目的，是解决 spring.codec.max-in-memory-size 不生效
        ServerRequest serverRequest = ServerRequest.create(exchange, codecConfigurer.getReaders());
        Mono<String> modifiedBody =
                serverRequest
                        .bodyToMono(String.class)
                        .flatMap(
                                body -> {
                                    gatewayLog.setRequestBody(body);
                                    return Mono.just(body);
                                });

        // 创建 BodyInserter 对象
        BodyInserter<Mono<String>, ReactiveHttpOutputMessage> bodyInserter =
                BodyInserters.fromPublisher(modifiedBody, String.class);
        // 创建 CachedBodyOutputMessage 对象
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(exchange.getRequest().getHeaders());
        headers.remove(HttpHeaders.CONTENT_LENGTH);
        CachedBodyOutputMessage outputMessage = new CachedBodyOutputMessage(exchange, headers);
        // 通过 BodyInserter 将 Request Body 写入到 CachedBodyOutputMessage 中
        return bodyInserter
                .insert(outputMessage, new BodyInserterContext())
                .then(
                        Mono.defer(
                                () -> {
                                    // 包装 Request，用于缓存 Request Body
                                    ServerHttpRequest decoratedRequest =
                                            requestDecorate(exchange, headers, outputMessage);
                                    // 包装 Response，用于记录 Response Body
                                    ServerHttpResponseDecorator decoratedResponse =
                                            recordResponseLog(exchange, gatewayLog);
                                    return chain.filter(
                                                    exchange.mutate()
                                                            .request(decoratedRequest)
                                                            .response(decoratedResponse)
                                                            .build())
                                            .doFinally(signalType -> writeAccessLog(gatewayLog));
                                }));
    }

    /** 记录响应日志 通过 DataBufferFactory 解决响应体分段传输问题。 */
    private ServerHttpResponseDecorator recordResponseLog(
            ServerWebExchange exchange, AccessLog gatewayLog) {
        ServerHttpResponse response = exchange.getResponse();
        return new ServerHttpResponseDecorator(response) {

            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                if (body instanceof Flux) {
                    DataBufferFactory bufferFactory = response.bufferFactory();
                    // 计算执行时间
                    gatewayLog.setEndTime(LocalDateTime.now());
                    gatewayLog.setDuration(
                            (int)
                                    (Duration.between(
                                                    gatewayLog.getStartTime(),
                                                    gatewayLog.getEndTime())
                                            .toMillis()));
                    // 设置其它字段
                    gatewayLog.setUserId(SecurityFrameworkUtil.getLoginUserId(exchange));
                    gatewayLog.setUserType(SecurityFrameworkUtil.getLoginUserType(exchange));
                    gatewayLog.setResponseHeaders(response.getHeaders());
                    gatewayLog.setHttpStatus((HttpStatus) response.getStatusCode());

                    // 响应体捕获开关 + 大小门控：开关关闭或 content-length 已知且超上限时
                    // 直接透传，不做全量 buffer（防内存放大）
                    long responseLength = response.getHeaders().getContentLength();
                    boolean captureBody =
                            accessLogProperties.isIncludeResponseBody()
                                    && responseLength <= accessLogProperties.getBodyCacheLimit();

                    // 获取响应类型，如果是 json 就打印
                    String originalResponseContentType =
                            exchange.getAttribute(
                                    ServerWebExchangeUtils.ORIGINAL_RESPONSE_CONTENT_TYPE_ATTR);
                    if (captureBody
                            && StringUtils.isNotBlank(originalResponseContentType)
                            && originalResponseContentType.contains("application/json")) {
                        Flux<? extends DataBuffer> fluxBody = Flux.from(body);
                        return super.writeWith(
                                fluxBody.buffer()
                                        .map(
                                                dataBuffers -> {
                                                    // 设置 response body 到网关日志
                                                    byte[] content = readContent(dataBuffers);
                                                    String responseResult =
                                                            new String(
                                                                    content,
                                                                    StandardCharsets.UTF_8);
                                                    gatewayLog.setResponseBody(responseResult);

                                                    // 响应
                                                    return bufferFactory.wrap(content);
                                                }));
                    }
                }
                // if body is not a flux. never got there.
                return super.writeWith(body);
            }
        };
    }

    // ========== 参考 ModifyRequestBodyGatewayFilterFactory 中的方法 ==========

    /**
     * 请求装饰器，支持重新计算 headers、body 缓存
     *
     * @param exchange 请求
     * @param headers 请求头
     * @param outputMessage body 缓存
     * @return 请求装饰器
     */
    private ServerHttpRequestDecorator requestDecorate(
            ServerWebExchange exchange,
            HttpHeaders headers,
            CachedBodyOutputMessage outputMessage) {
        return new ServerHttpRequestDecorator(exchange.getRequest()) {

            @Override
            public HttpHeaders getHeaders() {
                long contentLength = headers.getContentLength();
                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.putAll(super.getHeaders());
                if (contentLength > 0) {
                    httpHeaders.setContentLength(contentLength);
                } else {
                    // TODO: this causes a 'HTTP/1.1 411 Length Required'
                    httpHeaders.set(HttpHeaders.TRANSFER_ENCODING, "chunked");
                }
                return httpHeaders;
            }

            @Override
            public Flux<DataBuffer> getBody() {
                return outputMessage.getBody();
            }
        };
    }

    // ========== 参考 ModifyResponseBodyGatewayFilterFactory 中的方法 ==========

    private byte[] readContent(List<? extends DataBuffer> dataBuffers) {
        // 合并多个流集合，解决返回体分段传输
        DataBufferFactory dataBufferFactory = new DefaultDataBufferFactory();
        DataBuffer join = dataBufferFactory.join(dataBuffers);
        byte[] content = new byte[join.readableByteCount()];
        join.read(content);
        // 释放掉内存
        DataBufferUtils.release(join);
        return content;
    }
}
