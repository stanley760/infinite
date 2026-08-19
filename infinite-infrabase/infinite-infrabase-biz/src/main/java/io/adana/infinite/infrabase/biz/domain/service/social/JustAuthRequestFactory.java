package io.adana.infinite.infrabase.biz.domain.service.social;

import io.adana.infinite.infrabase.api.domain.enums.SocialTypeEnum;
import io.adana.infinite.infrabase.biz.infrastructure.config.JustAuthProperties;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.zhyd.oauth.config.AuthConfig;
import me.zhyd.oauth.request.AuthDingTalkV2Request;
import me.zhyd.oauth.request.AuthGithubRequest;
import me.zhyd.oauth.request.AuthGoogleRequest;
import me.zhyd.oauth.request.AuthRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * JustAuth 请求工厂：{@code SocialTypeEnum} → JustAuth {@code AuthRequest}
 *
 * <p>平台映射（JustAuth 内置 + 自定义扩展）：
 *
 * <ul>
 *   <li>GITHUB → {@link AuthGithubRequest}（内置）
 *   <li>GOOGLE → {@link AuthGoogleRequest}（内置）
 *   <li>DINGTALK → {@link AuthDingTalkV2Request}（内置，钉钉新版 v1.0 API；uuid = unionId， 与旧实现
 *       user-name-attribute: unionId 一致，存量绑定不受影响）
 *   <li>LARK → {@link AuthLarkRequest}（自定义扩展：内置 {@code AuthFeishuRequest} 基于飞书已废弃的 v1 授权
 *       协议，自定义实现走现行 v3 协议，标准 RFC 6749）
 * </ul>
 *
 * <p>state 缓存统一走 {@link RedisAuthStateCache}（Redis，多实例共享）。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JustAuthRequestFactory {

    private final JustAuthProperties justAuthProperties;
    private final RedisAuthStateCache redisAuthStateCache;

    /**
     * 按社交平台类型构建 AuthRequest
     *
     * @param socialType {@link SocialTypeEnum} 的 type 值
     * @throws IllegalArgumentException 平台类型不支持
     * @throws IllegalStateException 平台未配置（justauth.type.{platform}.* 缺失）
     */
    public AuthRequest getAuthRequest(Integer socialType) {
        SocialTypeEnum typeEnum = SocialTypeEnum.valueOfType(socialType);
        if (typeEnum == null) {
            throw new IllegalArgumentException("不支持的社交平台类型: " + socialType);
        }

        JustAuthProperties.TypeConfig typeConfig =
                justAuthProperties.getType().get(typeEnum.name().toLowerCase());
        if (typeConfig == null
                || !StringUtils.hasText(typeConfig.getClientId())
                || !StringUtils.hasText(typeConfig.getClientSecret())) {
            throw new IllegalStateException("社交平台客户端未配置: " + typeEnum.name());
        }

        AuthConfig config =
                AuthConfig.builder()
                        .clientId(typeConfig.getClientId())
                        .clientSecret(typeConfig.getClientSecret())
                        .redirectUri(typeConfig.getRedirectUri())
                        .scopes(typeConfig.getScopes())
                        .build();

        return switch (typeEnum) {
            case GITHUB -> new AuthGithubRequest(config, redisAuthStateCache);
            case GOOGLE -> new AuthGoogleRequest(config, redisAuthStateCache);
            case DINGTALK -> new AuthDingTalkV2Request(config, redisAuthStateCache);
            case LARK -> new AuthLarkRequest(config, redisAuthStateCache);
        };
    }

    /** 校验平台配置是否就绪（配置缺失时返回 false，用于健康检查/启动日志） */
    public boolean isConfigured(Integer socialType) {
        SocialTypeEnum typeEnum = SocialTypeEnum.valueOfType(socialType);
        if (typeEnum == null) {
            return false;
        }
        JustAuthProperties.TypeConfig typeConfig =
                justAuthProperties.getType().get(typeEnum.name().toLowerCase());
        return Objects.nonNull(typeConfig)
                && StringUtils.hasText(typeConfig.getClientId())
                && StringUtils.hasText(typeConfig.getClientSecret());
    }
}
