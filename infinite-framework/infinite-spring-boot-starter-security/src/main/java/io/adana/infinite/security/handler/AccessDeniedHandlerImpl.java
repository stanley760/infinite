package io.adana.infinite.security.handler;

import io.adana.infinite.framework.common.domain.consts.CommonBizConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.ServletUtil;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.ExceptionTranslationFilter;

/**
 * 访问一个需要认证的 URL 资源，已经认证（登录）但是没有权限的情况下，返回 {@link GlobalErrorCodeConstants#FORBIDDEN} 错误码。
 *
 * <p>补充：Spring Security 通过 {@link
 * ExceptionTranslationFilter#handleAccessDeniedException(HttpServletRequest, HttpServletResponse,
 * FilterChain, AccessDeniedException)} 方法，调用当前类
 *
 * @author 芋道源码
 */
@Slf4j
@SuppressWarnings("JavadocReference")
public class AccessDeniedHandlerImpl implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException, ServletException {
        // 打印 warn 的原因是，不定期合并 warn，看看有没恶意破坏
        log.warn(
                "[commence][访问 URL({}) 时，用户({}) 权限不够]",
                request.getRequestURI(),
                SecurityFrameworkUtil.getLoginUserId(),
                e);
        // 返回 4003
        ServletUtil.writeJSON(
                response, BaseResponse.error(CommonBizConstant.RESOURCE_FORBIDDEN_CODE));
    }
}
