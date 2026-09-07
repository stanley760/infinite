package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsLog;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsLogEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * SmsLog 转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射，toDomain 保留手动实现（聚合字段无 setter，需静态工厂 + assignId 回填）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SmsLogConverter {

    SmsLogEntity toEntity(SmsLog smsLog);

    /** 日志领域模型 ← 持久化对象 */
    default SmsLog toDomain(SmsLogEntity entity) {
        if (entity == null) return null;
        SmsLog log =
                SmsLog.create(
                        entity.getChannelId(),
                        entity.getTemplateId(),
                        entity.getMobile(),
                        entity.getParams(),
                        entity.getApiCode(),
                        entity.getApiMsg(),
                        entity.getSendStatus());
        log.assignId(entity.getId());
        log.setCreateTime(entity.getCreateTime());
        return log;
    }
}
