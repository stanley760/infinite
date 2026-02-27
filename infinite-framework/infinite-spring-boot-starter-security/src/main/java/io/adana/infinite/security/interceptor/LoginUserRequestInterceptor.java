package io.adana.infinite.security.interceptor;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import lombok.extern.slf4j.Slf4j;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * LoginUser 的 RequestInterceptor 实现类：Feign 请求时，将 {@link LoginUser} 设置到 header 中，继续透传给被调用的服务
 *
 * @author 芋道源码
 */
@Slf4j
public class LoginUserRequestInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate requestTemplate) {
        LoginUser user = SecurityFrameworkUtil.getLoginUser();
        if (user == null) {
            return;
        }
        try {
            String userStr = JacksonUtil.toJsonString(user);
            // 编码，避免中文乱码
            userStr = URLEncoder.encode(userStr, StandardCharsets.UTF_8);
            requestTemplate.header(SecurityFrameworkUtil.LOGIN_USER_HEADER, userStr);
        } catch (Exception ex) {
            log.error("[apply][序列化 LoginUser({}) 发生异常]", user, ex);
            throw ex;
        }
    }

}
