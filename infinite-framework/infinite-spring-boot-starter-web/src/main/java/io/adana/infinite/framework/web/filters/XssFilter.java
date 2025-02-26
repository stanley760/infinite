package io.adana.infinite.framework.web.filters;

import io.adana.infinite.framework.web.wrapper.XssHttpServletRequestWrapper;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;


import java.io.IOException;

/**
 * @Author simon
 * @Email merin@outlook.com
 * @Date 2019/2/27
 * @Description xssFilter
 */
@WebFilter(filterName = "xssFilter", urlPatterns = {"/*"})
@Component
@Slf4j
public class XssFilter implements Filter {

    @Override
    public void init(FilterConfig config) throws ServletException {
        log.info("Enable xssFilter.");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        XssHttpServletRequestWrapper xssRequest = new XssHttpServletRequestWrapper(
                (HttpServletRequest) request);
        chain.doFilter(xssRequest, response);
    }

    @Override
    public void destroy() {
        log.info("Close the filter");
    }

}
