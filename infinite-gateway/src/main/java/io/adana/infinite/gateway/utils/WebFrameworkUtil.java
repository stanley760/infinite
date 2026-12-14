package io.adana.infinite.gateway.utils;

import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * @author stanley
 * @version 1.0
 * @description
 * @date 2026-06-26 14:58
 */
@Slf4j
public class WebFrameworkUtil {

    private static final String HEADER_TENANT_ID = "tenant-id";

    private WebFrameworkUtil() {}

    public static Mono<Void> writeJson(ServerWebExchange exchange, Object object) {
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return response.writeWith(
                Mono.fromSupplier(
                        () -> {
                            DataBufferFactory bufferFactory = response.bufferFactory();
                            try {
                                return bufferFactory.wrap(JacksonUtil.toJsonByteArray(object));
                            } catch (Exception ex) {
                                ServerHttpRequest request = exchange.getRequest();
                                log.error(
                                        "[writeJson][uri({}/{}) 发生异常]",
                                        request.getURI(),
                                        request.getMethod(),
                                        ex);
                                return bufferFactory.wrap(new byte[0]);
                            }
                        }));
    }

    /**
     * 将 Gateway 请求中的 header，设置到 HttpHeaders 中
     *
     * @param tenantId 租户编号
     * @param httpHeaders WebClient 的请求
     */
    public static void setTenantIdHeader(Long tenantId, HttpHeaders httpHeaders) {
        if (tenantId == null) {
            return;
        }
        httpHeaders.set(HEADER_TENANT_ID, String.valueOf(tenantId));
    }

    /**
     * 将租户编号写入转发下游的请求头，覆盖客户端自报的 {@code tenant-id}
     *
     * <p>仅用于登录态请求：租户取自令牌的 {@code tid}，调用方须已验签。
     *
     * @param exchange 请求
     * @param tenantId 令牌中的租户编号
     * @return 改写后的请求
     */
    public static ServerWebExchange withTenantId(ServerWebExchange exchange, Long tenantId) {
        if (tenantId == null) {
            return exchange;
        }
        ServerHttpRequest request =
                exchange.getRequest()
                        .mutate()
                        .headers(httpHeaders -> setTenantIdHeader(tenantId, httpHeaders))
                        .build();
        return exchange.mutate().request(request).build();
    }

    public static Long getTenantId(ServerWebExchange exchange) {
        String tenantId = exchange.getRequest().getHeaders().getFirst(HEADER_TENANT_ID);
        return NumberUtils.isCreatable(tenantId) ? Long.valueOf(tenantId) : null;
    }

    /**
     * 获取客户端真实 IP 地址。
     *
     * <p>优先从反向代理 Header（X-Forwarded-For、X-Real-IP 等）获取， 处理多级反向代理场景（IP 以逗号分隔时取第一个非 unknown 的值）； 兜底从
     * {@code remoteAddress} 获取。
     *
     * @param exchange 请求
     * @param otherHeader 额外的 Header 名称
     * @return 客户端 IP 地址
     */
    public static String getClientIpAddr(ServerWebExchange exchange, String... otherHeader) {
        String[] headers = {
            "X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP",
            "WL-Proxy-Client-IP", "HTTP_CLIENT_IP", "HTTP_X_FORWARDED_FOR"
        };
        if (ArrayUtils.isNotEmpty(otherHeader)) {
            headers = ArrayUtils.addAll(headers, otherHeader);
        }

        // 方式一，通过 header 获取
        String ip;
        for (String header : headers) {
            ip = exchange.getRequest().getHeaders().getFirst(header);
            if (!NetUtil.isUnknownIp(ip)) {
                return NetUtil.getMultistageReverseProxyIp(ip);
            }
        }

        // 方式二，通过 remoteAddress 获取
        if (exchange.getRequest().getRemoteAddress() == null) {
            return null;
        }
        ip = exchange.getRequest().getRemoteAddress().getHostString();
        return NetUtil.getMultistageReverseProxyIp(ip);
    }

    /**
     * 获得请求匹配的 Route 路由
     *
     * @param exchange 请求
     * @return 路由
     */
    public static Route getGatewayRoute(ServerWebExchange exchange) {
        return exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
    }
}
