package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.api.domain.dto.ApiAccessLogResponse;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiAccessLog;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.OperateInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.RequestContext;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.RequestInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.ResultInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.TimeProfile;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiAccessLogEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * API 访问日志领域模型 ↔ 持久化对象转换器
 *
 * <p>处理值对象到 Entity 平铺字段的映射：
 *
 * <ul>
 *   <li>{@link RequestInfo} → requestMethod / requestUrl / requestParams / responseBody
 *   <li>{@link RequestContext} → userIp / userAgent
 *   <li>{@link OperateInfo} → operateModule / operateName / operateType
 *   <li>{@link TimeProfile} → beginTime / endTime / duration
 *   <li>{@link ResultInfo} → resultCode / resultMsg
 * </ul>
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ApiAccessLogConverter {

    private static Result getResult(ApiAccessLogEntity entity) {
        RequestInfo requestInfo =
                new RequestInfo(
                        entity.getRequestMethod(), entity.getRequestUrl(),
                        entity.getRequestParams(), entity.getResponseBody());

        RequestContext requestContext =
                new RequestContext(entity.getUserIp(), entity.getUserAgent());

        OperateInfo operateInfo =
                new OperateInfo(
                        entity.getOperateModule(),
                        entity.getOperateName(),
                        entity.getOperateType());

        TimeProfile timeProfile =
                new TimeProfile(entity.getBeginTime(), entity.getEndTime(), entity.getDuration());

        ResultInfo resultInfo = new ResultInfo(entity.getResultCode(), entity.getResultMsg());
        return new Result(requestInfo, requestContext, operateInfo, timeProfile, resultInfo);
    }

    @Mapping(source = "logId.value", target = "id")
    @Mapping(source = "requestInfo.requestMethod", target = "requestMethod")
    @Mapping(source = "requestInfo.requestUrl", target = "requestUrl")
    @Mapping(source = "requestInfo.requestParams", target = "requestParams")
    @Mapping(source = "requestInfo.responseBody", target = "responseBody")
    @Mapping(source = "requestContext.userIp", target = "userIp")
    @Mapping(source = "requestContext.userAgent", target = "userAgent")
    @Mapping(source = "operateInfo.operateModule", target = "operateModule")
    @Mapping(source = "operateInfo.operateName", target = "operateName")
    @Mapping(source = "operateInfo.operateType", target = "operateType")
    @Mapping(source = "timeProfile.beginTime", target = "beginTime")
    @Mapping(source = "timeProfile.endTime", target = "endTime")
    @Mapping(source = "timeProfile.duration", target = "duration")
    @Mapping(source = "resultInfo.resultCode", target = "resultCode")
    @Mapping(source = "resultInfo.resultMsg", target = "resultMsg")
    ApiAccessLogEntity toEntity(ApiAccessLog accessLog);

    default ApiAccessLog toDomain(ApiAccessLogEntity entity) {
        Result result = getResult(entity);
        return ApiAccessLog.create(
                entity.getTraceId(),
                entity.getUserId(),
                entity.getUserType(),
                entity.getApplicationName(),
                result.requestInfo(),
                result.requestContext(),
                result.operateInfo(),
                result.timeProfile(),
                result.resultInfo());
    }

    ApiAccessLogResponse toResponse(ApiAccessLogEntity entity);

    record Result(
            RequestInfo requestInfo,
            RequestContext requestContext,
            OperateInfo operateInfo,
            TimeProfile timeProfile,
            ResultInfo resultInfo) {}
}
