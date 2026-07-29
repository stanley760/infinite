package io.adana.infinite.security.tenant;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.web.config.tenant.TenantProperties;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 多租�?Security Web 过滤�?
 *
 * <ol>
 *   <li>如果是登录用户，校验是否有权限访问该租户，避免越�?
 *   <li>如果请求未带租户编号，检查是否是忽略�?URL，否则拒绝访�?
 *   <li>校验租户是否合法（未禁用、未到期等）
 * </ol>
 *
 * @author stanley
 */
@Slf4j
public class TenantSecurityWebFilter extends OncePerRequestFilter {

    private final TenantProperties tenantProperties;
    private final Set<String> ignoreUrls;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final TenantFrameworkService tenantFrameworkService;

    public TenantSecurityWebFilter(
            TenantProperties tenantProperties,
            Set<String> ignoreUrls,
            TenantFrameworkService tenantFrameworkService) {
        this.tenantProperties = tenantProperties;
        this.ignoreUrls = ignoreUrls;
        this.tenantFrameworkService = tenantFrameworkService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Long tenantId = TenantContextHolder.getTenantId();

        // 1. 登录用户校验租户越权
        LoginUser user = SecurityFrameworkUtil.getLoginUser();
        if (user != null) {
            if (tenantId == null) {
                tenantId = user.getTenantId();
                TenantContextHolder.setTenantId(tenantId);
            } else if (!Objects.equals(user.getTenantId(), tenantId)) {
                log.error(
                        "[TenantSecurityWebFilter][租户({}) User({}) 越权访问租户({}) URL({}/{})]",
                        user.getTenantId(),
                        user.getId(),
                        tenantId,
                        request.getRequestURI(),
                        request.getMethod());
                writeErrorResponse(
                        response, ResultCodeEnum.RESOURCE_FORBIDDEN.getCode(), "您无权访问该租户的数�?);
                return;
            }
        }

        // 2. 非忽�?URL，校验租户合法�?
        if (!isIgnoreUrl(request)) {
            if (tenantId == null) {
                log.error(
                        "[TenantSecurityWebFilter][URL({}/{}) 未传递租户编号]",
                        request.getRequestURI(),
                        request.getMethod());
                writeErrorResponse(
                        response, ResultCodeEnum.REQUEST_PARAM_ERROR.getCode(), "请求的租户标识未传�?);
                return;
            }
            try {
                tenantFrameworkService.validTenant(tenantId);
            } catch (Throwable ex) {
                log.error("[TenantSecurityWebFilter][租户({}) 校验失败]", tenantId, ex);
                writeErrorResponse(
                        response, ResultCodeEnum.RESOURCE_FORBIDDEN.getCode(), ex.getMessage());
                return;
            }
        } else {
            if (tenantId == null) {
                TenantContextHolder.setIgnore(true);
            }
        }

        chain.doFilter(request, response);
    }

    private boolean isIgnoreUrl(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (ignoreUrls.contains(uri) || tenantProperties.getIgnoreUrls().contains(uri)) {
            return true;
        }
        for (String url : tenantProperties.getIgnoreUrls()) {
            if (pathMatcher.match(url, uri)) {
                return true;
            }
        }
        for (String url : ignoreUrls) {
            if (pathMatcher.match(url, uri)) {
                return true;
            }
        }
        return false;
    }

    private void writeErrorResponse(HttpServletResponse response, int code, String message)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter()
                .write("{\"code\":" + code + ",\"msg\":\"" + message + "\",\"data\":null}");
    }
}
