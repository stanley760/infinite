package io.adana.infinite.gateway.utils;

import io.adana.infinite.framework.common.utils.MapUtil;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.common.utils.security.LoginUserHeaderSigner;
import io.adana.infinite.gateway.filter.token.LoginUser;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

@Slf4j
public class SecurityFrameworkUtil {

    private static final String AUTHORIZATION_HEADER = "Authorization";

    /** HEADER 认证头 value 的前缀 */
    public static final String AUTHORIZATION_BEARER = "Bearer";

    public static final String LOGIN_USER_HEADER = "login-user";

    private static final String LOGIN_USER_ID_ATTR = "login-user-id";
    private static final String LOGIN_USER_TYPE_ATTR = "login-user-type";

    private SecurityFrameworkUtil() {}

    /**
     * 从请求中，获得认证 Token
     *
     * @param exchange 请求
     * @return 认证 Token
     */
    public static String obtainAuthorization(ServerWebExchange exchange) {
        String authorization = exchange.getRequest().getHeaders().getFirst(AUTHORIZATION_HEADER);
        if (!StringUtils.hasText(authorization)) {
            return null;
        }
        int index = authorization.indexOf(AUTHORIZATION_BEARER + " ");
        // 未找到
        if (index == -1) {
            return null;
        }
        return authorization.substring(index + 7).trim();
    }

    public static void setLoginUser(ServerWebExchange exchange, LoginUser user) {
        exchange.getAttributes().put(LOGIN_USER_ID_ATTR, user.getId());
        exchange.getAttributes().put(LOGIN_USER_TYPE_ATTR, user.getUserType());
    }

    /**
     * 移除请求头的用户
     *
     * <p>同时移除 login-user 与其签名头 login-user-sign，防止客户端伪造（含配合下游验签的防御纵深）
     *
     * @param exchange 请求
     * @return 请求
     */
    public static ServerWebExchange removeLoginUser(ServerWebExchange exchange) {
        // 如果不包含，直接返回
        if (!exchange.getRequest().getHeaders().containsHeader(LOGIN_USER_HEADER)
                && !exchange.getRequest()
                        .getHeaders()
                        .containsHeader(LoginUserHeaderSigner.SIGN_HEADER)) {
            return exchange;
        }
        // 如果包含，则移除。参考 RemoveRequestHeaderGatewayFilterFactory 实现
        ServerHttpRequest request =
                exchange.getRequest()
                        .mutate()
                        .headers(
                                httpHeaders -> {
                                    httpHeaders.remove(LOGIN_USER_HEADER);
                                    httpHeaders.remove(LoginUserHeaderSigner.SIGN_HEADER);
                                })
                        .build();
        return exchange.mutate().request(request).build();
    }

    /**
     * 获得登录用户的编号
     *
     * @param exchange 请求
     * @return 用户编号
     */
    public static Long getLoginUserId(ServerWebExchange exchange) {
        return MapUtil.getLong(exchange.getAttributes(), LOGIN_USER_ID_ATTR);
    }

    /**
     * 获得登录用户的类型
     *
     * @param exchange 请求
     * @return 用户类型
     */
    public static Integer getLoginUserType(ServerWebExchange exchange) {
        return MapUtil.getInt(exchange.getAttributes(), LOGIN_USER_TYPE_ATTR);
    }

    /**
     * 将 user 并设置到 login-user 的请求头，使用 json 存储值（不签名，兼容旧调用方）
     *
     * @param builder 请求
     * @param user 用户
     */
    public static void setLoginUserHeader(ServerHttpRequest.Builder builder, LoginUser user) {
        setLoginUserHeader(builder, user, null);
    }

    /**
     * 将 user 并设置到 login-user 的请求头，使用 json 存储值
     *
     * <p>配置共享密钥时同步附加 HMAC-SHA256 签名头（login-user-sign）， 供下游验签防御内网直连伪造 login-user
     *
     * @param builder 请求
     * @param user 用户
     * @param secret 签名密钥（{@code infinite.security.login-user.secret}），为空不签名
     */
    public static void setLoginUserHeader(
            ServerHttpRequest.Builder builder, LoginUser user, String secret) {
        try {
            String userStr = JacksonUtil.toJsonString(user);
            // 编码，避免中文乱码
            userStr = URLEncoder.encode(userStr, StandardCharsets.UTF_8);
            builder.header(LOGIN_USER_HEADER, userStr);
            // 签名针对 URL 编码后的原始值，下游须在解码前验签
            String sign = LoginUserHeaderSigner.sign(userStr, secret);
            if (sign != null) {
                builder.header(LoginUserHeaderSigner.SIGN_HEADER, sign);
            }
        } catch (Exception ex) {
            log.error("[setLoginUserHeader][序列化 user({}) 发生异常]", user, ex);
            throw ex;
        }
    }
}
