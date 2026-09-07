package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsTemplateEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * SmsTemplate 转换器
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SmsTemplateConverter {

    @Mapping(target = "id", source = "id")
    SmsTemplateEntity toEntity(SmsTemplate smstemplate);

    @Mapping(target = "id", source = "id")
    SmsTemplate toDomain(SmsTemplateEntity entity);
}
