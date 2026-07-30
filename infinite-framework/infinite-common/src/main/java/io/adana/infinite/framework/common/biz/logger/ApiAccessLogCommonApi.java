package io.adana.infinite.framework.common.biz.logger;

import io.adana.infinite.framework.common.biz.logger.dto.ApiAccessLogCreateReqDTO;
import io.adana.infinite.framework.common.exception.BaseResponse;
import jakarta.validation.Valid;
import org.springframework.scheduling.annotation.Async;

/**
 * @author ss
 */
public interface ApiAccessLogCommonApi {

    BaseResponse<Boolean> createApiAccessLog(@Valid ApiAccessLogCreateReqDTO createDTO);

    @Async
    default void createApiAccessLogAsync(ApiAccessLogCreateReqDTO createDTO) {
        createApiAccessLog(createDTO).checkError();
    }
}
