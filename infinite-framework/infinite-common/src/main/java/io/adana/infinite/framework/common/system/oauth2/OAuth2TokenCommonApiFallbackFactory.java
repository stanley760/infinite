package io.adana.infinite.framework.common.system.oauth2;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCreateReqDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenRespDTO;
import org.springframework.cloud.openfeign.FallbackFactory;

/**
 * @author stanley
 * @description:
 * @date 2026-03-04 10:19
 * @version 1.0
 */
public class OAuth2TokenCommonApiFallbackFactory implements FallbackFactory<OAuth2TokenCommonApi> {
    @Override
    public OAuth2TokenCommonApi create(Throwable cause) {
        return new OAuth2TokenCommonApi() {
            @Override
            public BaseResponse<OAuth2AccessTokenRespDTO> createAccessToken(
                    OAuth2AccessTokenCreateReqDTO reqDTO) {
                throw new ServerException(
                        "system服务 ---- 创建访问令牌接口 ----服务降级: " + cause.getCause(), cause);
            }

            @Override
            public BaseResponse<OAuth2AccessTokenCheckRespDTO> checkAccessToken(
                    String accessToken) {
                throw new ServerException(
                        "system服务 ---- 校验访问令牌接口 ----服务降级: " + cause.getCause(), cause);
            }

            @Override
            public BaseResponse<OAuth2AccessTokenRespDTO> removeAccessToken(String accessToken) {
                throw new ServerException(
                        "system服务 ---- 移除访问令牌接口 ----服务降级: " + cause.getCause(), cause);
            }

            @Override
            public BaseResponse<OAuth2AccessTokenRespDTO> refreshAccessToken(
                    String refreshToken, String clientId) {
                throw new ServerException(
                        "system服务 ---- 刷新访问令牌接口 ----服务降级: " + cause.getCause(), cause);
            }
        };
    }
}
