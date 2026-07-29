package io.adana.infinite.framework.common.biz.logger;

import io.adana.infinite.framework.common.biz.logger.dto.ApiErrorLogCreateReqDTO;
import io.adana.infinite.framework.common.exception.BaseResponse;
import jakarta.validation.Valid;
import org.springframework.scheduling.annotation.Async;

public interface ApiErrorLogCommonApi {

    BaseResponse<Boolean> createApiErrorLog(@Valid ApiErrorLogCreateReqDTO createDTO);

    @Async
    default void createApiErrorLogAsync(ApiErrorLogCreateReqDTO createDTO) {
        createApiErrorLog(createDTO).checkError();
    }
}
