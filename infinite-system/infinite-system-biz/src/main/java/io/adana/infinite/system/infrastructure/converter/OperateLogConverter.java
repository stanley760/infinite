package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.OperateLog;
import io.adana.infinite.system.domain.model.valueobject.OperateDetail;
import io.adana.infinite.system.domain.model.valueobject.OperateRequestContext;
import io.adana.infinite.system.domain.model.valueobject.OperateRequestInfo;
import io.adana.infinite.system.infrastructure.persistence.logger.OperateLogEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 操作日志领域模型 ↔ 持久化对象转换器
 *
 * <p>处理值对象到 Entity 平铺字段的双向映射：
 *
 * <ul>
 *   <li>{@link OperateDetail} ↔ type / subType / bizId / action / extra
 *   <li>{@link OperateRequestInfo} ↔ requestMethod / requestUrl
 *   <li>{@link OperateRequestContext} ↔ userIp / userAgent
 * </ul>
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OperateLogConverter {

    // ===== 领域模型 → 持久化对象（值对象嵌套属性 → 平铺字段） =====

    @Mapping(source = "logId.value", target = "id")
    @Mapping(source = "operateDetail.type", target = "type")
    @Mapping(source = "operateDetail.subType", target = "subType")
    @Mapping(source = "operateDetail.bizId", target = "bizId")
    @Mapping(source = "operateDetail.action", target = "action")
    @Mapping(source = "operateDetail.extra", target = "extra")
    @Mapping(source = "requestInfo.requestMethod", target = "requestMethod")
    @Mapping(source = "requestInfo.requestUrl", target = "requestUrl")
    @Mapping(source = "requestContext.userIp", target = "userIp")
    @Mapping(source = "requestContext.userAgent", target = "userAgent")
    OperateLogEntity toEntity(OperateLog log);

    // ===== 持久化对象 → 领域模型（平铺字段 → 值对象组装） =====

    default OperateLog toDomain(OperateLogEntity entity) {
        if (entity == null) {
            return null;
        }

        OperateDetail operateDetail =
                new OperateDetail(
                        entity.getType(),
                        entity.getSubType(),
                        entity.getBizId(),
                        entity.getAction(),
                        entity.getExtra());

        OperateRequestInfo requestInfo =
                new OperateRequestInfo(entity.getRequestMethod(), entity.getRequestUrl());

        OperateRequestContext requestContext =
                new OperateRequestContext(entity.getUserIp(), entity.getUserAgent());

        OperateLog operateLog =
                OperateLog.create(
                        entity.getTraceId(),
                        entity.getUserId(),
                        entity.getUserType(),
                        operateDetail,
                        requestInfo,
                        requestContext);
        operateLog.clearDomainEvents();
        return operateLog;
    }
}
