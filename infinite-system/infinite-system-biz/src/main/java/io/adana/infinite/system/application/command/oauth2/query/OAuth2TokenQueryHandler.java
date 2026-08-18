package io.adana.infinite.system.application.command.oauth2.query;

import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.service.OAuth2TokenDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — OAuth2 令牌读操作
 *
 * <p>checkAccessToken 为本地验签 + ver 比对（不再查库 access token 表），供 RPC 调用方过渡使用。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2TokenQueryHandler {

    private final OAuth2TokenDomainService oAuth2TokenDomainService;

    /** 校验访问令牌（无效/过期/已吊销抛异常） */
    public OAuth2AccessToken checkAccessToken(String accessToken) {
        return oAuth2TokenDomainService.checkAccessToken(accessToken);
    }
}
