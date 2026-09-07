package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsLog;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsLogEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * SmsLog 转换器
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SmsLogConverter {

    @Mapping(target = "id", source = "id")
    SmsLogEntity toEntity(SmsLog smslog);

    @Mapping(target = "id", source = "id")
    SmsLog toDomain(SmsLogEntity entity);
}
