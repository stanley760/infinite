package io.adana.infinite.framework.data.permission.rpc;

import io.adana.infinite.framework.data.permission.util.DataPermissionUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

/**
 * HTTP Web 请求侧数据权限过滤器
 *
 * <p>当外部请求（前端/网关）通过 HTTP 调用本服务时，本过滤器负责从请求 Header 中
 * 读取数据权限禁用标记，并据此决定是否在当前请求链路中禁用数据权限。
 *
 * <p>处理逻辑：
 *
 * <ol>
 *   <li>读取 HTTP Header {@code data-permission-disable}
 *   <li>若 Header 值为 {@code true}，则通过 {@link DataPermissionUtils#executeIgnore(Runnable)}
 *       包裹整个请求链路，使当前线程的数据权限检查被跳过
 *   <li>若 Header 不存在或非 true，则正常执行请求链路，数据权限按默认规则生效
 * </ol>
 *
 * <p>与 {@link DataPermissionDubboProviderFilter} 的区别：
 * 本过滤器拦截 HTTP 入口（Servlet Filter），而 {@link DataPermissionDubboProviderFilter}
 * 拦截 Dubbo RPC 入口。两者共同覆盖了微服务的两种调用入口，确保数据权限禁用标记
 * 在任何入口路径下都能被正确识别。
 *
 * @see DataPermissionDubboProviderFilter Dubbo Provider 侧数据权限过滤器
 * @see DataPermissionUtils#executeIgnore(Runnable) 禁用数据权限的工具方法
 */
public class DataPermissionWebFilter extends OncePerRequestFilter {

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
