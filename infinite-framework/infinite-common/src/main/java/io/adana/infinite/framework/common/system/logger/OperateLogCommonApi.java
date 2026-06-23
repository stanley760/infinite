package io.adana.infinite.framework.common.system.logger;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/02/26 11:45
 */
@FeignClient(
        name = RpcConstant.SYSTEM_NAME,
        fallbackFactory = OperateLogCommonApiFallbackFactory.class)
public interface OperateLogCommonApi {
    String PREFIX = RpcConstant.SYSTEM_API_PREFIX + "/operate-log";

    @PostMapping(PREFIX + "/create")
    @Operation(summary = "创建操作日志")
    BaseResponse<Boolean> createOperateLog(@Valid @RequestBody OperateLogCreateReqDTO dto);

    @Async
    default void createOperateLogAsync(OperateLogCreateReqDTO dto) {
        createOperateLog(dto).checkError();
    }
}
