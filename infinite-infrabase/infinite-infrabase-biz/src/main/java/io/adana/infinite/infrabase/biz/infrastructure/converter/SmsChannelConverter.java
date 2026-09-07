package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsChannelEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * SmsChannel 转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射，toDomain 保留手动实现（聚合 id 无 setter，需静态工厂 + assignId 回填）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SmsChannelConverter {

    SmsChannelEntity toEntity(SmsChannel smsChannel);

    /** 渠道领域模型 ← 持久化对象 */
    default SmsChannel toDomain(SmsChannelEntity entity) {
        if (entity == null) return null;
        SmsChannel channel =
                SmsChannel.create(
                        entity.getName(),
                        entity.getProvider(),
                        entity.getApiKey(),
                        entity.getApiSecret(),
                        entity.getSdkAppId(),
                        entity.getSignName(),
                        entity.getStatus(),
                        entity.getRemark());
        channel.assignId(entity.getId());
        return channel;
    }
}
