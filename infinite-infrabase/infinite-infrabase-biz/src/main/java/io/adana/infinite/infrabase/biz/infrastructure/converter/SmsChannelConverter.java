package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsChannelEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * SmsChannel 转换器
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SmsChannelConverter {

    @Mapping(target = "id", source = "id")
    SmsChannelEntity toEntity(SmsChannel smschannel);

    @Mapping(target = "id", source = "id")
    SmsChannel toDomain(SmsChannelEntity entity);
}
