package io.adana.infinite.framework.common.system.oauth2;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenCreateReqDTO;
import io.adana.infinite.framework.common.system.oauth2.dto.OAuth2AccessTokenRespDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(
        name = RpcConstant.SYSTEM_NAME,
        fallbackFactory = OAuth2TokenCommonApiFallbackFactory.class)
@Tag(name = "RPC 服务 - OAuth2.0 令牌")
public interface OAuth2TokenCommonApi {

    String PREFIX = RpcConstant.SYSTEM_API_PREFIX + "/oauth2/token";

    /** 校验 Token 的 URL 地址，主要是提供给 Gateway 使用 */
    @SuppressWarnings("HttpUrlsUsage")
    String URL_CHECK = "http://" + RpcConstant.SYSTEM_NAME + PREFIX + "/check";

    @PostMapping(PREFIX + "/create")
    @Operation(summary = "创建访问令牌")
    BaseResponse<OAuth2AccessTokenRespDTO> createAccessToken(
            @Valid @RequestBody OAuth2AccessTokenCreateReqDTO reqDTO);

    @GetMapping(PREFIX + "/check")
    @Operation(summary = "校验访问令牌")
    @Parameter(name = "accessToken", description = "访问令牌", required = true, example = "tudou")
    BaseResponse<OAuth2AccessTokenCheckRespDTO> checkAccessToken(
            @RequestParam("accessToken") String accessToken);

    @DeleteMapping(PREFIX + "/remove")
    @Operation(summary = "移除访问令牌")
    @Parameter(name = "accessToken", description = "访问令牌", required = true, example = "tudou")
    BaseResponse<OAuth2AccessTokenRespDTO> removeAccessToken(
            @RequestParam("accessToken") String accessToken);

    @PutMapping(PREFIX + "/refresh")
    @Operation(summary = "刷新访问令牌")
    @Parameters({
        @Parameter(name = "refreshToken", description = "刷新令牌", required = true, example = "haha"),
        @Parameter(
                name = "clientId",
                description = "客户端编号",
                required = true,
                example = "yudaoyuanma")
    })
    BaseResponse<OAuth2AccessTokenRespDTO> refreshAccessToken(
            @RequestParam("refreshToken") String refreshToken,
            @RequestParam("clientId") String clientId);
}
