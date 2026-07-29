package io.adana.infinite.framework.data.permission.rpc;

import io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder;
import io.adana.infinite.framework.data.permission.util.DataPermissionUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.web.filter.OncePerRequestFilter;

public class DataPermissionRpcWebFilter extends OncePerRequestFilter {

    public static final String DISABLE_HEADER_NAME = "data-permission-disable";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String disable = request.getHeader(DISABLE_HEADER_NAME);
        if (Objects.equals(disable, Boolean.TRUE.toString())) {
            DataPermissionUtils.executeIgnore(
                    () -> {
                        try {
                            chain.doFilter(request, response);
                        } catch (IOException | ServletException e) {
                            throw new RuntimeException(e);
                        }
                    });
        } else {
            chain.doFilter(request, response);
        }
    }
}
