package io.adana.infinite.framework.common.system.oauth2;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCreateReqDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenRespDTO;
import jakarta.validation.Valid;

public interface OAuth2TokenCommonApi {

    BaseResponse<OAuth2AccessTokenRespDTO> createAccessToken(@Valid OAuth2AccessTokenCreateReqDTO reqDTO);

    BaseResponse<OAuth2AccessTokenCheckRespDTO> checkAccessToken(String accessToken);

    BaseResponse<OAuth2AccessTokenRespDTO> removeAccessToken(String accessToken);

    BaseResponse<OAuth2AccessTokenRespDTO> refreshAccessToken(String refreshToken, String clientId);
}
