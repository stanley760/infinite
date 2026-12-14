package io.adana.infinite.gateway.utils;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

/** 登录态请求的租户头改写：租户以令牌为准，覆盖客户端自报值 */
class TenantHeaderTest {

    @Test
    void withTenantId_overridesClientHeaderAndKeepsOthers() {
        ServerWebExchange exchange =
                MockServerWebExchange.from(
                        MockServerHttpRequest.get("/admin-api/system/user/page")
                                .header("tenant-id", "999")
                                .header("X-Trace", "abc")
                                .build());

        ServerWebExchange rewritten = WebFrameworkUtil.withTenantId(exchange, 5L);

        assertEquals("5", rewritten.getRequest().getHeaders().getFirst("tenant-id"));
        assertEquals("abc", rewritten.getRequest().getHeaders().getFirst("X-Trace"));
    }

    @Test
    void withTenantId_setsHeaderWhenAbsent() {
        ServerWebExchange exchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/admin-api/x").build());

        ServerWebExchange rewritten = WebFrameworkUtil.withTenantId(exchange, 0L);

        assertEquals("0", rewritten.getRequest().getHeaders().getFirst("tenant-id"));
    }

    @Test
    void withTenantId_keepsExchangeAttributes() {
        ServerWebExchange exchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/admin-api/x").build());
        exchange.getAttributes().put("whiteListPassed", true);

        ServerWebExchange rewritten = WebFrameworkUtil.withTenantId(exchange, 7L);

        // 改写的是同一个请求，链路上已记录的上下文不能丢
        assertEquals(true, rewritten.getAttributes().get("whiteListPassed"));
    }

    @Test
    void withTenantId_nullReturnsSameExchange() {
        ServerWebExchange exchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/admin-api/x").build());

        assertSame(exchange, WebFrameworkUtil.withTenantId(exchange, null));
    }

    @Test
    void getTenantId_readsHeader() {
        ServerWebExchange withHeader =
                MockServerWebExchange.from(
                        MockServerHttpRequest.get("/admin-api/x")
                                .header("tenant-id", "12")
                                .build());
        ServerWebExchange withoutHeader =
                MockServerWebExchange.from(MockServerHttpRequest.get("/admin-api/x").build());

        assertEquals(12L, WebFrameworkUtil.getTenantId(withHeader));
        assertNull(WebFrameworkUtil.getTenantId(withoutHeader));
    }
}
