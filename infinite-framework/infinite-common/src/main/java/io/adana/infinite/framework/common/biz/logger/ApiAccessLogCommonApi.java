package io.adana.infinite.framework.common.biz.logger;

import io.adana.infinite.framework.common.biz.logger.dto.ApiAccessLogCreateReqDTO;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * @author ss
 */
@FeignClient(
        name = RpcConstant.BIZ_NAME,
        fallbackFactory = ApiAccessLogCommonApiFallbackFactory.class)
@Tag(name = "RPC 服务 - API 访问日志")
public interface ApiAccessLogCommonApi {

    String PREFIX = RpcConstant.BIZ_API_PREFIX + "/api-access-log";

    @PostMapping(PREFIX + "/create")
    @Operation(summary = "创建 API 访问日志")
    BaseResponse<Boolean> createApiAccessLog(
            @Valid @RequestBody ApiAccessLogCreateReqDTO createDTO);

    /**
     * 【异步】创建 API 访问日志
     *
     * @param createDTO 访问日志 DTO
     */
    @Async
    default void createApiAccessLogAsync(ApiAccessLogCreateReqDTO createDTO) {
        createApiAccessLog(createDTO).checkError();
    }
}
