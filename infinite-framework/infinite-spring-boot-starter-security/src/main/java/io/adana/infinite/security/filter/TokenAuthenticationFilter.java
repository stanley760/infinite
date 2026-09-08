package io.adana.infinite.security.filter;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.ServletUtil;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenClaimsDTO;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenVerifier;
import io.adana.infinite.framework.common.utils.security.LoginUserHeaderSigner;
import io.adana.infinite.framework.web.exception.GlobalExceptionHandler;
import io.adana.infinite.framework.web.utils.WebFrameworkUtil;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.config.security.SecurityProperties;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Token 过滤器，验证 token 的有效性 验证通过后，获得 {@link io.adana.infinite.security.LoginUser} 信息，并加入到 Spring
 * Security 上下文
 *
 * <p>token 校验走本地验签（{@link JwtTokenVerifier}，RS256 + JWKS 公钥缓存），不再经 Dubbo 远程调用； 未配置 {@code
 * infinite.security.jwt.jwks-uri} 时 verifier 为空，仅信任网关注入的 login-user header。
 *
 * @author ss
 */
@RequiredArgsConstructor
@Slf4j
public class TokenAuthenticationFilter extends OncePerRequestFilter {

    private final SecurityProperties securityProperties;

    private final GlobalExceptionHandler globalExceptionHandler;

    /** JWT 本地验签器（可能为 null：未配置 jwks-uri 时仅信任网关 header） */
    private final JwtTokenVerifier jwtTokenVerifier;

    @Override
    @SuppressWarnings("NullableProblems")
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 情况一，基于 header[login-user] 获得用户，例如说来自 Gateway 或者其它服务透传
        LoginUser loginUser = buildLoginUserByHeader(request);

        // 情况二，基于 Token 获得用户
        // 注意，这里主要满足直接使用 Nginx 直接转发到 Spring Cloud 服务的场景。
        if (loginUser == null) {
            String token =
                    SecurityFrameworkUtil.obtainAuthorization(
                            request,
                            securityProperties.getTokenHeader(),
                            securityProperties.getTokenParameter());
            if (StringUtils.isNotEmpty(token)) {
                Integer userType = WebFrameworkUtil.getLoginUserType(request);
                try {
                    // 1.1 基于 token 构建登录用户
                    loginUser = buildLoginUserByToken(token, userType);
                    // 1.2 模拟 Login 功能，方便日常开发调试
                    if (loginUser == null) {
                        loginUser = mockLoginUser(request, token, userType);
                    }
                } catch (Throwable ex) {
                    BaseResponse<?> result =
                            globalExceptionHandler.allExceptionHandler(request, ex);
                    ServletUtil.writeJSON(response, result);
                    return;
                }
            }
        }

        // 设置当前用户
        if (loginUser != null) {
            SecurityFrameworkUtil.setLoginUser(loginUser, request);
        }
        // 继续过滤链
        chain.doFilter(request, response);
    }

    /**
     * 基于本地验签构建登录用户
     *
     * <p>验签失败返回 {@code null}（免登录接口可直接放行）。userInfo（nickname/deptId）不进 JWT claims， 正常链路由网关注入的
     * login-user header 携带；本路径（Nginx 直连）info 为空。
     *
     * @param token JWT 访问令牌
     * @param userType 请求路径要求的用户类型
     * @return 登录用户；验签失败或未启用本地验签返回 {@code null}
     */
    private LoginUser buildLoginUserByToken(String token, Integer userType) {
        // 未配置 jwks-uri（verifier 为空）时不校验，交由网关 header 通道
        if (jwtTokenVerifier == null) {
            return null;
        }
        JwtTokenClaimsDTO claims = jwtTokenVerifier.verify(token);
        if (claims == null) {
            return null;
        }
        // 用户类型不匹配，无权限
        // 注意：只有 /admin-api/* 和 /app-api/* 有 userType，才需要比对用户类型
        // 类似 WebSocket 的 /ws/* 连接地址，是不需要比对用户类型的
        if (userType != null && ObjectUtils.notEqual(claims.getUserType(), userType)) {
            throw new AccessDeniedException("错误的用户类型");
        }
        return new LoginUser()
                .setId(claims.getUserId())
                .setUserType(claims.getUserType())
                .setInfo(Map.of())
                .setTenantId(claims.getTenantId())
                .setScopes(claims.getScopes())
                .setExpiresTime(claims.getExpiresTime());
    }

    /**
     * TODO 模拟登录用户，方便日常开发调试 注意，在线上环境下，一定要关闭该功能！！！
     *
     * @param request 请求
     * @param token 模拟的 token，格式为 {@link SecurityProperties#getMockSecret()} + 用户编号
     * @param userType 用户类型
     * @return 模拟的 LoginUser
     */
    private LoginUser mockLoginUser(HttpServletRequest request, String token, Integer userType) {
        if (!securityProperties.getMockEnable()) {
            return null;
        }
        // 必须以 mockSecret 开头
        if (!token.startsWith(securityProperties.getMockSecret())) {
            return null;
        }
        // 构建模拟用户
        Long userId = Long.valueOf(token.substring(securityProperties.getMockSecret().length()));
        return new LoginUser()
                .setId(userId)
                .setUserType(userType)
                .setTenantId(WebFrameworkUtil.getTenantId(request));
    }

    private LoginUser buildLoginUserByHeader(HttpServletRequest request) {
        String loginUserStr = request.getHeader(SecurityFrameworkUtil.LOGIN_USER_HEADER);
        if (StringUtils.isEmpty(loginUserStr)) {
            return null;
        }
        // 签名校验：配置了共享密钥时必须验签通过才信任（防内网直连伪造 login-user），
        // 失败则忽略该 header 回退 token 本地验签路径
        String secret = securityProperties.getLoginUser().getSecret();
        if (StringUtils.isNotEmpty(secret)) {
            String sign = request.getHeader(LoginUserHeaderSigner.SIGN_HEADER);
            if (!LoginUserHeaderSigner.verify(loginUserStr, sign, secret)) {
                log.warn(
                        "[buildLoginUserByHeader][login-user header 签名校验失败, 忽略该 header"
                                + "（疑似伪造, 回退 token 验签路径）]");
                return null;
            }
        }
        try {
            loginUserStr = URLDecoder.decode(loginUserStr, StandardCharsets.UTF_8);
            LoginUser loginUser = JacksonUtil.parseToObject(loginUserStr, LoginUser.class);
            // 用户类型不匹配，无权限
            // 注意：只有 /admin-api/* 和 /app-api/* 有 userType，才需要比对用户类型
            // 类似 WebSocket 的 /ws/* 连接地址，是不需要比对用户类型的
            Integer userType = WebFrameworkUtil.getLoginUserType(request);
            if (userType != null
                    && loginUser != null
                    && ObjectUtils.notEqual(loginUser.getUserType(), userType)) {
                throw new AccessDeniedException("错误的用户类型");
            }
            return loginUser;
        } catch (Exception ex) {
            log.error("[buildLoginUserByHeader][解析 LoginUser({}) 发生异常]", loginUserStr, ex);
            throw ex;
        }
    }
}
