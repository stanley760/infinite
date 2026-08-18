package io.adana.infinite.infrabase.biz.infrastructure.converter;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SocialUser;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SocialUserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 社交用户转换器
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SocialUserConverter {

    @Mapping(source = "socialUserId.value", target = "id")
    @Mapping(target = "deleted", ignore = true)
    SocialUserEntity toEntity(SocialUser socialUser);

    /** 领域模型 ← PO */
    default SocialUser toDomain(SocialUserEntity entity) {
        if (entity == null) {
            return null;
        }
        SocialUser socialUser = SocialUser.create(entity.getType(), entity.getOpenid());
        socialUser.assignId(
                new io.adana.infinite.infrabase.biz.domain.model.valueobject.SocialUserId(
                        entity.getId()));
        socialUser.updateAuthInfo(
                entity.getCode(),
                entity.getState(),
                entity.getToken(),
                entity.getRawTokenInfo(),
                entity.getNickname(),
                entity.getAvatar(),
                entity.getRawUserInfo());
        return socialUser;
    }
}
