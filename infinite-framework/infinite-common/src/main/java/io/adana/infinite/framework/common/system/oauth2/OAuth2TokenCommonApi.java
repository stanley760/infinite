package io.adana.infinite.framework.common.system.oauth2;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCreateReqDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenRespDTO;
import jakarta.validation.Valid;

/**
 * @author sakura
 */
public interface OAuth2TokenCommonApi {

    String PREFIX = RpcConstant.SYSTEM_API_PREFIX + "/oauth2/token";

    /** 校验 Token 的 URL 地址，主要是提供给 Gateway 使用 */
    String URL_CHECK = "http://" + RpcConstant.SYSTEM_NAME + PREFIX + "/check";

    BaseResponse<OAuth2AccessTokenRespDTO> createAccessToken(
            @Valid OAuth2AccessTokenCreateReqDTO reqDTO);

    BaseResponse<OAuth2AccessTokenCheckRespDTO> checkAccessToken(String accessToken);

    BaseResponse<Boolean> removeAccessToken(Long userId, Integer userType);

    BaseResponse<OAuth2AccessTokenRespDTO> removeAccessToken(String accessToken);

    BaseResponse<OAuth2AccessTokenRespDTO> refreshAccessToken(String refreshToken, String clientId);
}
