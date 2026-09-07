package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsTemplateEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * SmsTemplate 转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射，toDomain 保留手动实现（聚合核心字段无 setter，需静态工厂 + assignId 回填）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SmsTemplateConverter {

    SmsTemplateEntity toEntity(SmsTemplate smsTemplate);

    /** 模板领域模型 ← 持久化对象 */
    default SmsTemplate toDomain(SmsTemplateEntity entity) {
        if (entity == null) return null;
        SmsTemplate template =
                SmsTemplate.create(
                        entity.getName(),
                        entity.getCode(),
                        entity.getChannelId(),
                        entity.getProviderTemplateId(),
                        entity.getContent(),
                        entity.getParams(),
                        entity.getStatus(),
                        entity.getRemark());
        template.assignId(entity.getId());
        return template;
    }
}
