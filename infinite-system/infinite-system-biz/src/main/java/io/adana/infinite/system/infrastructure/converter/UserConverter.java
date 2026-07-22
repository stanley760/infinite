package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.Password;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.infrastructure.persistence.po.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

/**
 * 用户转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射（含值对象拆箱和枚举转换）， toDomain 保留手动实现（因为需要静态工厂方法 + clearDomainEvents）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserConverter {

    @Mapping(source = "userId.value", target = "id")
    @Mapping(source = "password.hashedValue", target = "password")
    @Mapping(target = "status", qualifiedByName = "userStatusToCode")
    UserEntity toEntity(User user);

    UserResponse toResponse(UserEntity entity);

    /**
     * 用户领域模型 ← 持久化对象
     *
     * <p>手动实现：需要 User.create() 静态工厂 + 恢复值对象 + clearDomainEvents()
     */
    default User toDomain(UserEntity entity) {
        if (entity == null) return null;
        UserId userId = new UserId(entity.getId());
        Password password = new Password(entity.getPassword());
        String nickname = entity.getNickname();
        UserStatusEnum status =
                entity.getStatus() != null
                        ? UserStatusEnum.fromCode(entity.getStatus())
                        : UserStatusEnum.ENABLED;

        // 使用工厂方法创建用户
        User user =
                User.create(
                        userId,
                        entity.getUsername(),
                        password,
                        nickname,
                        entity.getCreatorId(),
                        entity.getCreatorName());

        // 恢复其他属性
        user.setRemark(entity.getRemark());
        user.setDeptId(entity.getDeptId());
        user.setPostIds(entity.getPostIds());
        user.setEmail(entity.getEmail());
        user.setMobile(entity.getMobile());
        user.setSex(entity.getSex());
        user.setAvatar(entity.getAvatar());
        user.setStatus(status);
        user.setLoginIp(entity.getLoginIp());
        user.setLoginDate(entity.getLoginDate());

        // 从数据库恢复的对象没有待发布的事件
        user.clearDomainEvents();
        return user;
    }

    @Named("userStatusToCode")
    default Integer userStatusToCode(UserStatusEnum status) {
        return status != null ? status.getCode() : null;
    }
}
