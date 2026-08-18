package io.adana.infinite.system.rpc.oauth2;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.oauth2.OAuth2TokenCommonApi;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCreateReqDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenRespDTO;
import io.adana.infinite.system.application.command.oauth2.AccessTokenCreateCommand;
import io.adana.infinite.system.application.command.oauth2.AccessTokenRefreshCommand;
import io.adana.infinite.system.application.command.oauth2.OAuth2TokenCommandHandler;
import io.adana.infinite.system.application.command.oauth2.query.OAuth2TokenQueryHandler;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * OAuth2 令牌 RPC 服务实现
 *
 * <p>实现框架级 {@link OAuth2TokenCommonApi}，供其它微服务（经 {@code @DubboReference}）校验/创建/移除/刷新令牌。 命令委托 {@link
 * OAuth2TokenCommandHandler}，查询委托 {@link OAuth2TokenQueryHandler}。
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.SYSTEM_VERSION,
        group = RpcConstant.SYSTEM_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class OAuth2TokenRpcServiceImpl implements OAuth2TokenCommonApi {

    private final OAuth2TokenCommandHandler oAuth2TokenCommandHandler;
    private final OAuth2TokenQueryHandler oAuth2TokenQueryHandler;

    @Override
    public BaseResponse<OAuth2AccessTokenRespDTO> createAccessToken(
            OAuth2AccessTokenCreateReqDTO reqDTO) {
        log.info(
                "RPC call: createAccessToken, userId={}, clientId={}",
                reqDTO.getUserId(),
                reqDTO.getClientId());
        AccessTokenCreateCommand command = new AccessTokenCreateCommand();
        command.setUserId(reqDTO.getUserId());
        command.setUserType(reqDTO.getUserType());
        command.setClientId(reqDTO.getClientId());
        command.setScopes(reqDTO.getScopes());
        OAuth2AccessToken token = oAuth2TokenCommandHandler.handleCreate(command);
        return success(toRespDTO(token));
    }

    @Override
    public BaseResponse<OAuth2AccessTokenCheckRespDTO> checkAccessToken(String accessToken) {
        log.info("RPC call: checkAccessToken, accessToken={}", accessToken);
        try {
            OAuth2AccessToken token = oAuth2TokenQueryHandler.checkAccessToken(accessToken);
            return success(toCheckDTO(token));
        } catch (ServerException e) {
            // 令牌不存在或已过期，返回 401 错误码（Dubbo 消费方 TokenAuthenticationFilter 据此返回 null）
            return BaseResponse.error(401, e.getMsg());
        }
    }

    @Override
    public BaseResponse<Boolean> removeAccessToken(Long userId, Integer userType) {
        log.info("RPC call: removeAccessToken, userId={}, userType={}", userId, userType);
        oAuth2TokenCommandHandler.handleRemoveByUser(userId, userType);
        return success(true);
    }

    @Override
    public BaseResponse<OAuth2AccessTokenRespDTO> removeAccessToken(String accessToken) {
        log.info("RPC call: removeAccessToken, accessToken={}", accessToken);
        OAuth2AccessToken token = oAuth2TokenCommandHandler.handleRemoveByToken(accessToken);
        return token == null ? success(null) : success(toRespDTO(token));
    }

    @Override
    public BaseResponse<OAuth2AccessTokenRespDTO> refreshAccessToken(
            String refreshToken, String clientId) {
        log.info(
                "RPC call: refreshAccessToken, refreshToken={}, clientId={}",
                refreshToken,
                clientId);
        AccessTokenRefreshCommand command = new AccessTokenRefreshCommand();
        command.setRefreshToken(refreshToken);
        command.setClientId(clientId);
        OAuth2AccessToken token = oAuth2TokenCommandHandler.handleRefresh(command);
        return success(toRespDTO(token));
    }

    // ===== DTO 映射 =====

    private OAuth2AccessTokenRespDTO toRespDTO(OAuth2AccessToken token) {
        OAuth2AccessTokenRespDTO dto = new OAuth2AccessTokenRespDTO();
        dto.setAccessToken(token.getAccessToken());
        dto.setRefreshToken(token.getRefreshToken());
        dto.setUserId(token.getUserId());
        dto.setUserType(token.getUserType());
        dto.setExpiresTime(token.getExpiresTime());
        return dto;
    }

    private OAuth2AccessTokenCheckRespDTO toCheckDTO(OAuth2AccessToken token) {
        OAuth2AccessTokenCheckRespDTO dto = new OAuth2AccessTokenCheckRespDTO();
        dto.setUserId(token.getUserId());
        dto.setUserType(token.getUserType());
        dto.setUserInfo(token.getUserInfo());
        dto.setTenantId(token.getTenantId());
        dto.setScopes(token.getScopes());
        dto.setExpiresTime(token.getExpiresTime());
        return dto;
    }
}
