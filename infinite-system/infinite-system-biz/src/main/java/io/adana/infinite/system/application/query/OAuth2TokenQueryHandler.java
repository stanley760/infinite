package io.adana.infinite.system.application.query;

import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.service.OAuth2TokenDomainService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — OAuth2 令牌读操作
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2TokenQueryHandler {

    private final OAuth2TokenDomainService oAuth2TokenDomainService;

    /** 校验访问令牌（不存在或已过期抛异常） */
    public OAuth2AccessToken checkAccessToken(String accessToken) {
        return oAuth2TokenDomainService.checkAccessToken(accessToken);
    }

    /** 获取访问令牌（不抛异常，不存在返回 empty） */
    public Optional<OAuth2AccessToken> getAccessToken(String accessToken) {
        return oAuth2TokenDomainService.getAccessToken(accessToken);
    }
}
