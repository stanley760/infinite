package io.adana.infinite.framework.common.system.logger;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import jakarta.validation.Valid;
import org.springframework.scheduling.annotation.Async;

public interface OperateLogCommonApi {

    BaseResponse<Long> createOperateLog(@Valid OperateLogCreateReqDTO dto);

    @Async
    default void createOperateLogAsync(OperateLogCreateReqDTO dto) {
        createOperateLog(dto).checkError();
    }
}
