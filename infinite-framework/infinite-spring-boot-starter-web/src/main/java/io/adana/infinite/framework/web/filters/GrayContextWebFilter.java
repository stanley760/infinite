package io.adana.infinite.framework.web.filters;

import io.adana.infinite.framework.common.context.GrayContextHolder;
import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 灰度上下文 Web 过滤器
 *
 * <p>将网关注入的 {@code x-gray-version} 与 {@code tag} 请求头解析到 {@link GrayContextHolder}， 供后续 Dubbo
 * Consumer Filter 在服务间调用时透传灰度标识。
 *
 * @author stanley
 */
public class GrayContextWebFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 提取灰度版本 Header
        String grayVersion = request.getHeader(GrayConstants.HEADER_GRAY_VERSION);
        if (StringUtils.hasText(grayVersion)) {
            GrayContextHolder.setGrayVersion(grayVersion);
        }
        // 提取开发者/环境标签 Header
        String grayTag = request.getHeader(GrayConstants.HEADER_TAG);
        if (StringUtils.hasText(grayTag)) {
            GrayContextHolder.setGrayTag(grayTag);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            GrayContextHolder.clear();
        }
    }
}
