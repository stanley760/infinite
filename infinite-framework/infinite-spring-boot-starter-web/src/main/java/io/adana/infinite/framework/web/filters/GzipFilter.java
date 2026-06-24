package io.adana.infinite.framework.web.filters;

import io.adana.infinite.framework.web.wrapper.UnzipRequestWrapper;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * @author ywb
 * @description: gzip filter
 * @date 2022-12-01 14:35
 * @version 1.0
 */
@Slf4j
@Component
public class GzipFilter implements Filter {

    private static final String CONTENT_ENCODING = "content-encoding";

    private static final String CONTENT_ENCODING_TYPE = "gzip";

    @Override
    public void init(FilterConfig filterConfig) {
        log.info("init GzipFilter.");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;

        String type = req.getHeader(CONTENT_ENCODING);
        if (StringUtils.equals(CONTENT_ENCODING_TYPE, type)) {
            UnzipRequestWrapper requestWrapper = new UnzipRequestWrapper(req);
            chain.doFilter(requestWrapper, response);
        } else {
            chain.doFilter(request, response);
        }
    }

    @Override
    public void destroy() {
        log.info("destroy GzipFilter");
    }
}
