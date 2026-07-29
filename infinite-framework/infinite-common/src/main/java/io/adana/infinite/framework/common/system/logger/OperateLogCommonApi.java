package io.adana.infinite.framework.common.system.logger;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import jakarta.validation.Valid;

public interface OperateLogCommonApi {

    BaseResponse<Boolean> createOperateLog(@Valid OperateLogCreateReqDTO dto);
}
