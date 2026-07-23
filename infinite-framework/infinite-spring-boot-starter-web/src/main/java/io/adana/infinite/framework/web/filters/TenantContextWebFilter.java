package io.adana.infinite.framework.web.filters;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.tenant.context.TenantContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 多租户 Context Web 过滤器
 *
 * <p>将请求 Header 中的 {@code tenant-id} 解析出来，添加到 {@link TenantContextHolder} 中， 使后续的 DB、缓存等操作可以获得租户编号。
 *
 * @author stanley
 */
public class TenantContextWebFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 从 Header 中提取租户 ID
        String tenantIdStr = request.getHeader(RpcConstant.HEADER_TENANT_ID);
        if (tenantIdStr != null && !tenantIdStr.isEmpty()) {
            try {
                Long tenantId = Long.parseLong(tenantIdStr);
                TenantContextHolder.setTenantId(tenantId);
            } catch (NumberFormatException ignored) {
                // 无效的租户 ID，不设置
            }
        }
        try {
            chain.doFilter(request, response);
        } finally {
            TenantContextHolder.clear();
        }
    }
}
