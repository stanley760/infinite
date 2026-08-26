package io.adana.infinite.framework.web.filters;

import static org.junit.jupiter.api.Assertions.*;

import io.adana.infinite.framework.common.context.GrayContextHolder;
import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class GrayContextWebFilterTest {

    @AfterEach
    void tearDown() {
        GrayContextHolder.clear();
    }

    @Test
    void headers_populateHolder() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(GrayConstants.HEADER_GRAY_VERSION, "v2");
        request.addHeader(GrayConstants.HEADER_TAG, "stanley");

        // 过滤器在链执行后清理上下文，因此在链内断言 Header 已写入 Holder
        MockFilterChain chain =
                new MockFilterChain() {
                    @Override
                    public void doFilter(
                            jakarta.servlet.ServletRequest req,
                            jakarta.servlet.ServletResponse res) {
                        assertEquals("v2", GrayContextHolder.getGrayVersion());
                        assertEquals("stanley", GrayContextHolder.getGrayTag());
                    }
                };
        new GrayContextWebFilter().doFilter(request, new MockHttpServletResponse(), chain);
    }

    @Test
    void missingHeaders_holderStaysEmpty() throws Exception {
        new GrayContextWebFilter()
                .doFilter(
                        new MockHttpServletRequest(),
                        new MockHttpServletResponse(),
                        new MockFilterChain());
        assertNull(GrayContextHolder.getGrayVersion());
        assertNull(GrayContextHolder.getGrayTag());
    }

    @Test
    void holderVisible_insideChain_andCleared_after() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(GrayConstants.HEADER_GRAY_VERSION, "v2");
        MockFilterChain chain =
                new MockFilterChain() {
                    @Override
                    public void doFilter(
                            jakarta.servlet.ServletRequest req,
                            jakarta.servlet.ServletResponse res) {
                        assertEquals("v2", GrayContextHolder.getGrayVersion()); // 链内可见
                    }
                };
        new GrayContextWebFilter().doFilter(request, new MockHttpServletResponse(), chain);
        assertNull(GrayContextHolder.getGrayVersion()); // 链后清理
    }
}
