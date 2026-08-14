package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.api.domain.dto.ApiErrorLogResponse;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiErrorLog;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.*;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiErrorLogEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 错误日志转换器
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 9:46
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ApiErrorLogConverter {

    ApiErrorLogResponse toResponse(ApiErrorLogEntity entity);

    @Mapping(source = "errorId.value", target = "id")
    @Mapping(source = "requestInfo.requestMethod", target = "requestMethod")
    @Mapping(source = "requestInfo.requestUrl", target = "requestUrl")
    @Mapping(source = "requestInfo.requestParams", target = "requestParams")
    @Mapping(source = "requestContext.userIp", target = "userIp")
    @Mapping(source = "requestContext.userAgent", target = "userAgent")
    @Mapping(source = "exceptionInfo.exceptionTime", target = "exceptionTime")
    @Mapping(source = "exceptionInfo.exceptionName", target = "exceptionName")
    @Mapping(source = "exceptionInfo.exceptionMessage", target = "exceptionMessage")
    @Mapping(
            source = "exceptionInfo.exceptionRootCauseMessage",
            target = "exceptionRootCauseMessage")
    @Mapping(source = "exceptionInfo.exceptionStackTrace", target = "exceptionStackTrace")
    @Mapping(source = "exceptionInfo.exceptionClassName", target = "exceptionClassName")
    @Mapping(source = "exceptionInfo.exceptionFileName", target = "exceptionFileName")
    @Mapping(source = "exceptionInfo.exceptionMethodName", target = "exceptionMethodName")
    @Mapping(source = "exceptionInfo.exceptionLineNumber", target = "exceptionLineNumber")
    @Mapping(source = "processInfo.processStatus", target = "processStatus")
    @Mapping(source = "processInfo.processTime", target = "processTime")
    @Mapping(source = "processInfo.processUserId", target = "processUserId")
    ApiErrorLogEntity toEntity(ApiErrorLog errorLog);

    default ApiErrorLog toDomain(ApiErrorLogEntity entity) {
        RequestInfo requestInfo =
                new RequestInfo(
                        entity.getRequestMethod(),
                        entity.getRequestUrl(),
                        entity.getRequestParams());

        RequestContext requestContext =
                new RequestContext(entity.getUserIp(), entity.getUserAgent());

        ExceptionInfo exceptionInfo =
                new ExceptionInfo(
                        entity.getExceptionTime(),
                        entity.getExceptionName(),
                        entity.getExceptionMessage(),
                        entity.getExceptionRootCauseMessage(),
                        entity.getExceptionStackTrace(),
                        entity.getExceptionClassName(),
                        entity.getExceptionFileName(),
                        entity.getExceptionMethodName(),
                        entity.getExceptionLineNumber());
        ProcessInfo processInfo =
                new ProcessInfo(
                        entity.getProcessStatus(),
                        entity.getProcessTime(),
                        entity.getProcessUserId());
        return ApiErrorLog.reconstitute(
                new ErrorLogId(entity.getId()),
                entity.getTraceId(),
                entity.getUserId(),
                entity.getUserType(),
                entity.getApplicationName(),
                requestInfo,
                requestContext,
                exceptionInfo,
                processInfo);
    }
}
