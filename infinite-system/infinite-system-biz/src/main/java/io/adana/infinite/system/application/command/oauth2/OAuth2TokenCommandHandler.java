package io.adana.infinite.system.application.command.oauth2;

import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.adana.infinite.system.domain.service.OAuth2TokenDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS 命令端 — OAuth2 令牌写操作
 *
 * <p>委托 {@link OAuth2TokenDomainService} 处理跨聚根的令牌签发/刷新/注销逻辑。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2TokenCommandHandler {

    private final OAuth2TokenDomainService oAuth2TokenDomainService;

    /** 签发访问令牌 */
    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleCreate(AccessTokenCreateCommand command) {
        return oAuth2TokenDomainService.createAccessToken(
                command.getUserId(),
                command.getUserType(),
                command.getClientId(),
                command.getScopes());
    }

    /** 刷新访问令牌 */
    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleRefresh(AccessTokenRefreshCommand command) {
        return oAuth2TokenDomainService.refreshAccessToken(
                command.getRefreshToken(), command.getClientId());
    }

    /** 根据访问令牌字符串注销（级联删除访问令牌与刷新令牌，需原子） */
    @Transactional(rollbackFor = Exception.class)
    public OAuth2AccessToken handleRemoveByToken(String accessToken) {
        return oAuth2TokenDomainService.removeAccessToken(accessToken);
    }

    /** 根据用户注销其所有令牌（踢下线）（删除 access + refresh，需原子） */
    @Transactional(rollbackFor = Exception.class)
    public void handleRemoveByUser(Long userId, Integer userType) {
        oAuth2TokenDomainService.removeAccessToken(userId, userType);
    }
}
