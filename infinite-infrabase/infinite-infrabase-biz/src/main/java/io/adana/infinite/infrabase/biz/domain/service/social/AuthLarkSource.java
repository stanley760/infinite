package io.adana.infinite.infrabase.biz.domain.service.social;

import me.zhyd.oauth.config.AuthSource;
import me.zhyd.oauth.request.AuthDefaultRequest;

/**
 * 飞书（Lark）自定义 AuthSource
 *
 * <p>JustAuth 1.16.7 虽内置 AuthFeishuRequest，但其走飞书已废弃的 v1 授权协议（需先调 auth/v3 获取 app_access_token 再换取
 * user_access_token，且复用 AuthStateCache 缓存 app token），故按 JustAuth 扩展规范自定义 v3 协议端点（标准 RFC 6749，官方文档：
 * get-user-access-token-v3）：
 *
 * <ul>
 *   <li>authorize: {@code accounts.feishu.cn/open-apis/authen/v1/authorize}（标准 client_id +
 *       response_type=code）
 *   <li>token: {@code accounts.feishu.cn/oauth/v3/token}（JSON POST，snake_case）
 *   <li>userInfo: {@code open.feishu.cn/open-apis/authen/v1/user_info}（Bearer 头，响应 data 包装，v2
 *       已标记历史版本）
 * </ul>
 *
 * @author stanley
 */
public enum AuthLarkSource implements AuthSource {
    LARK;

    @Override
    public String authorize() {
        return "https://accounts.feishu.cn/open-apis/authen/v1/authorize";
    }

    @Override
    public String accessToken() {
        return "https://accounts.feishu.cn/oauth/v3/token";
    }

    @Override
    public String userInfo() {
        return "https://open.feishu.cn/open-apis/authen/v1/user_info";
    }

    @Override
    public Class<? extends AuthDefaultRequest> getTargetClass() {
        return AuthLarkRequest.class;
    }
}
