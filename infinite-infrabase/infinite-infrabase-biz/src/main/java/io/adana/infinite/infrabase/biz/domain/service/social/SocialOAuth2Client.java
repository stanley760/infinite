package io.adana.infinite.infrabase.biz.domain.service.social;

import io.adana.infinite.framework.common.infrabase.social.enums.SocialTypeEnum;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * OAuth2 第三方平台交互客户端
 *
 * <p>封装授权码换取 access_token + 获取用户信息的完整 server-to-server 流程。 使用 {@link WebClient} 进行非阻塞 HTTP
 * 调用，适配微服务高并发场景。
 *
 * <p>与 Spring Security OAuth2 Login 的区别： Login 流程面向浏览器重定向（需 SecurityFilterChain + oauth2Login()），
 * 本组件面向后端服务（接收前端传来的 code，server-to-server 换取 token）。
 *
 * <p>各平台差异通过 {@code ClientRegistration} 配置抹平（Nacos spring.security.oauth2.client.*）。
 *
 * @author stanley
 */
@Slf4j
@Component
public class SocialOAuth2Client {

    private final WebClient webClient;
    private final ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    public SocialOAuth2Client(ClientRegistrationRepository clientRegistrationRepository) {
        this.clientRegistrationRepository = clientRegistrationRepository;
        this.webClient = WebClient.builder().build();
    }

    /**
     * 授权码换取 access_token
     *
     * @param socialType 社交平台类型
     * @param code 授权码
     * @param redirectUri 回调地址（需与授权时一致）
     * @return access_token 响应（含 access_token/token_type/expires_in/refresh_token 等）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> exchangeCodeForToken(
            Integer socialType, String code, String redirectUri) {
        ClientRegistration registration = getRegistration(socialType);

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", AuthorizationGrantType.AUTHORIZATION_CODE.getValue());
        formData.add("code", code);
        formData.add("redirect_uri", redirectUri);
        formData.add("client_id", registration.getClientId());
        formData.add("client_secret", registration.getClientSecret());

        String tokenUri = registration.getProviderDetails().getTokenUri();

        log.debug("[exchangeCodeForToken] socialType={}, tokenUri={}", socialType, tokenUri);

        Map<String, Object> response =
                webClient
                        .post()
                        .uri(tokenUri)
                        .header(
                                "Authorization",
                                "Basic "
                                        + Base64.getEncoder()
                                                .encodeToString(
                                                        (registration.getClientId()
                                                                        + ":"
                                                                        + registration
                                                                                .getClientSecret())
                                                                .getBytes(StandardCharsets.UTF_8)))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(BodyInserters.fromFormData(formData))
                        .retrieve()
                        .bodyToMono(Map.class)
                        .block();

        if (response == null || !response.containsKey("access_token")) {
            String err = response != null ? String.valueOf(response.get("error")) : "null response";
            log.error(
                    "[exchangeCodeForToken] token 交换失败, socialType={}, error={}", socialType, err);
            throw new IllegalStateException("OAuth2 token 交换失败: " + err);
        }

        log.info(
                "[exchangeCodeForToken] success, socialType={}, tokenType={}",
                socialType,
                response.get("token_type"));
        return response;
    }

    /**
     * 使用 access_token 获取用户信息
     *
     * @param socialType 社交平台类型
     * @param accessToken 访问令牌
     * @return 用户信息（JSON Map，字段因平台而异）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchUserInfo(Integer socialType, String accessToken) {
        ClientRegistration registration = getRegistration(socialType);
        String userInfoUri = registration.getProviderDetails().getUserInfoEndpoint().getUri();
        String userNameAttr =
                registration.getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName();

        log.debug(
                "[fetchUserInfo] socialType={}, userInfoUri={}, userNameAttr={}",
                socialType,
                userInfoUri,
                userNameAttr);

        Map<String, Object> userInfo =
                webClient
                        .get()
                        .uri(userInfoUri)
                        .header("Authorization", "Bearer " + accessToken)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .block();

        if (userInfo == null) {
            log.error("[fetchUserInfo] 获取用户信息失败, socialType={}", socialType);
            throw new IllegalStateException("OAuth2 获取用户信息失败");
        }

        log.info("[fetchUserInfo] success, socialType={}, keys={}", socialType, userInfo.keySet());
        return userInfo;
    }

    /**
     * 获取 ClientRegistration（各平台的 client-id/secret/token-uri/user-info-uri 配置）
     *
     * <p>配置来源：Nacos {@code spring.security.oauth2.client.registration.{registrationId}.*}
     */
    public ClientRegistration getRegistration(Integer socialType) {
        SocialTypeEnum typeEnum = SocialTypeEnum.valueOfType(socialType);
        if (typeEnum == null) {
            throw new IllegalArgumentException("不支持的社交平台类型: " + socialType);
        }

        String registrationId = typeEnum.name().toLowerCase();
        ClientRegistration registration =
                clientRegistrationRepository.findByRegistrationId(registrationId);
        if (registration == null) {
            throw new IllegalStateException("社交平台客户端未配置: " + registrationId);
        }
        return registration;
    }
}
