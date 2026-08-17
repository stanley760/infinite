package io.adana.infinite.system.interfaces.admin.oauth2;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.system.application.query.OAuth2TokenQueryHandler;
import io.adana.infinite.system.domain.model.aggregate.OAuth2AccessToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * OAuth2 令牌 HTTP 控制器
 *
 * <p>暴露 {@code /rpc-api/system/oauth2/token/check} 供网关 ({@code LoginTokenAuthFilter}) 经 HTTP 校验令牌。
 * 响应体为 {@link BaseResponse} 包装的 {@link OAuth2AccessTokenCheckRespDTO}；令牌无效或过期时返回 code=401，
 * 网关据此跳过缓存。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/rpc-api/system/oauth2/token")
@RequiredArgsConstructor
@Tag(name = "OAuth2 令牌校验", description = "供网关/内部服务校验令牌")
public class OAuth2TokenController {

    private final OAuth2TokenQueryHandler oAuth2TokenQueryHandler;

    @GetMapping("/check")
    @PermitAll
    @Operation(summary = "校验访问令牌")
    public BaseResponse<OAuth2AccessTokenCheckRespDTO> checkAccessToken(
            @RequestParam("accessToken") String accessToken) {
        try {
            OAuth2AccessToken token = oAuth2TokenQueryHandler.checkAccessToken(accessToken);
            return success(toCheckDTO(token));
        } catch (ServerException e) {
            // 令牌不存在或已过期，返回 401（网关据此返回 LOGIN_USER_EMPTY，避免缓存过期令牌）
            return BaseResponse.error(401, e.getMsg());
        }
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
