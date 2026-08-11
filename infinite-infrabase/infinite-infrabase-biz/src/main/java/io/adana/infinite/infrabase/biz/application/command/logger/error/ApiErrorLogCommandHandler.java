package io.adana.infinite.infrabase.biz.application.command.logger.error;

import com.mybatisflex.core.paginate.Page;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.infrabase.api.domain.dto.ApiErrorLogResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.ApiErrorLogPageQuery;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiErrorLog;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.ExceptionInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.ProcessInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.RequestContext;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.RequestInfo;
import io.adana.infinite.infrabase.biz.domain.repository.ApiErrorLogRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.ApiErrorLogConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.ApiErrorLogMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiErrorLogEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 9:28
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiErrorLogCommandHandler {



    private final ApiErrorLogRepository apiErrorLogRepository;

    public Long handleCreate(ApiErrorLogCreateCommand command) {
        RequestInfo requestInfo =
                new RequestInfo(
                        command.getRequestMethod(), command.getRequestUrl(),
                        command.getRequestParams());

        RequestContext requestContext = new RequestContext(command.getUserIp(), command.getUserAgent());

        ExceptionInfo exceptionInfo = new ExceptionInfo(command.getExceptionTime(), command.getExceptionName(),
                command.getExceptionMessage(), command.getExceptionRootCauseMessage(),
                command.getExceptionStackTrace(), command.getExceptionClassName(),
                command.getExceptionFileName(), command.getExceptionMethodName(),
                command.getExceptionLineNumber());

        ProcessInfo processInfo = new ProcessInfo(command.getProcessStatus(), command.getProcessTime(),
                command.getProcessUserId());

        ApiErrorLog apiErrorLog = ApiErrorLog.create(command.getTraceId(),
                command.getUserId(),
                command.getUserType(),
                command.getApplicationName(),
                requestInfo,
                requestContext,
                exceptionInfo,
                processInfo);
        return apiErrorLogRepository.save(apiErrorLog);
    }


}
