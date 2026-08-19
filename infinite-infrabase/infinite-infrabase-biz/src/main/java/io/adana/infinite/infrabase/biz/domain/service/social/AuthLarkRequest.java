package io.adana.infinite.infrabase.biz.domain.service.social;

import com.alibaba.fastjson.JSONObject;
import com.xkcoding.http.support.HttpHeader;
import java.util.HashMap;
import java.util.Map;
import me.zhyd.oauth.cache.AuthStateCache;
import me.zhyd.oauth.config.AuthConfig;
import me.zhyd.oauth.exception.AuthException;
import me.zhyd.oauth.model.AuthCallback;
import me.zhyd.oauth.model.AuthToken;
import me.zhyd.oauth.model.AuthUser;
import me.zhyd.oauth.request.AuthDefaultRequest;
import me.zhyd.oauth.utils.GlobalAuthUtils;
import me.zhyd.oauth.utils.HttpUtils;
import me.zhyd.oauth.utils.UrlBuilder;

/**
 * 飞书（Lark）OAuth2 请求（v3 协议，标准 RFC 6749）
 *
 * <p>v3 authorize/token 均为标准参数（client_id + response_type=code）；token 端点为 JSON POST
 * （snake_case，accounts.feishu.cn 域）；userInfo 端点响应包了一层 {@code data}。openid 取 {@code open_id}。
 *
 * @author stanley
 */
public class AuthLarkRequest extends AuthDefaultRequest {

    public AuthLarkRequest(AuthConfig config) {
        super(config, AuthLarkSource.LARK);
    }

    public AuthLarkRequest(AuthConfig config, AuthStateCache authStateCache) {
        super(config, AuthLarkSource.LARK, authStateCache);
    }

    @Override
    public String authorize(String state) {
        return UrlBuilder.fromBaseUrl(source.authorize())
                .queryParam("client_id", config.getClientId())
                .queryParam("response_type", "code")
                .queryParam("redirect_uri", GlobalAuthUtils.urlEncode(config.getRedirectUri()))
                .queryParam("state", getRealState(state))
                .build();
    }

    @Override
    public AuthToken getAccessToken(AuthCallback authCallback) {
        Map<String, Object> params = new HashMap<>();
        params.put("grant_type", "authorization_code");
        params.put("client_id", config.getClientId());
        params.put("client_secret", config.getClientSecret());
        params.put("code", authCallback.getCode());
        params.put("redirect_uri", config.getRedirectUri());

        String response =
                new HttpUtils(config.getHttpConfig())
                        .post(source.accessToken(), JSONObject.toJSONString(params))
                        .getBody();
        JSONObject object = JSONObject.parseObject(response);
        if (object.getIntValue("code") != 0 || !object.containsKey("access_token")) {
            throw new AuthException(response, AuthLarkSource.LARK);
        }
        return AuthToken.builder()
                .accessToken(object.getString("access_token"))
                .refreshToken(object.getString("refresh_token"))
                .expireIn(object.getIntValue("expires_in"))
                .build();
    }

    @Override
    public AuthUser getUserInfo(AuthToken authToken) {
        HttpHeader header = new HttpHeader();
        header.add("Authorization", "Bearer " + authToken.getAccessToken());

        String response =
                new HttpUtils(config.getHttpConfig())
                        .get(source.userInfo(), null, header, false)
                        .getBody();
        JSONObject object = JSONObject.parseObject(response);
        if (object.getIntValue("code") != 0) {
            throw new AuthException(response, AuthLarkSource.LARK);
        }
        JSONObject data = object.getJSONObject("data");

        return AuthUser.builder()
                .rawUserInfo(data)
                .uuid(data.getString("open_id"))
                .username(data.getString("en_name"))
                .nickname(data.getString("name"))
                .avatar(data.getString("avatar_url"))
                .token(authToken)
                .source(source.toString())
                .build();
    }
}
