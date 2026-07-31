package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.OperateLog;
import io.adana.infinite.system.infrastructure.persistence.sys.OperateLogEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 10:56
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OperateLogConverter {

    @Mapping(source = "logId.value", target = "id")
    OperateLogEntity toEntity(OperateLog log);

    default OperateLog toDomain(OperateLogEntity entity) {
        if (entity == null) {
            return null;
        }
        OperateLog operateLog =
                OperateLog.create(
                        entity.getTraceId(),
                        entity.getUserId(),
                        entity.getUserType(),
                        entity.getType(),
                        entity.getSubType(),
                        entity.getBizId(),
                        entity.getAction(),
                        entity.getExtra(),
                        entity.getRequestMethod(),
                        entity.getRequestUrl(),
                        entity.getUserIp(),
                        entity.getUserAgent());
        operateLog.clearDomainEvents();
        return operateLog;
    }
}
