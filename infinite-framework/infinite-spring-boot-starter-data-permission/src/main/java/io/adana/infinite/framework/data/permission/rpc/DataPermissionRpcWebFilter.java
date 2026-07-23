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

/**
 * 针对 {@link DataPermissionRequestInterceptor} 的 RPC 调用，设置 {@link DataPermissionContextHolder} 的上下文
 *
 * <p>当上游服务通过 Feign Header 传递了禁用标记时，本 Filter 会在当前请求中禁用数据权限。
 *
 * @author stanley
 */
public class DataPermissionRpcWebFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String disable = request.getHeader(DataPermissionRequestInterceptor.DISABLE_HEADER_NAME);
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
