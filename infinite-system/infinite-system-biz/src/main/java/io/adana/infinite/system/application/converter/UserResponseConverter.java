package io.adana.infinite.system.application.converter;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户响应转换器
 * <p>
 * 使用 MapStruct 将领域模型（User聚合根）转换为响应对象（Response）
 * 位于应用层，符合 DDD 分层架构
 * </p>
 * @author stanley
 */
@Mapper(componentModel = "spring")
public interface UserResponseConverter {

    /**
     * 将用户聚合根转换为用户响应对象
     *
     * @param user 用户聚合根
     * @return 用户响应对象
     */
    @Mapping(source = "userId.value", target = "userId")
    @Mapping(source = "username.value", target = "username")
    @Mapping(source = "gender.code", target = "gender")
    @Mapping(source = "avatar.value", target = "avatar")
    @Mapping(source = "email.value", target = "email")
    @Mapping(source = "phone.value", target = "phone")
    @Mapping(source = "status.code", target = "status")
    @Mapping(source = "status.description", target = "statusDesc")
    @Mapping(source = "lastLoginIp", target = "lastLoginIp")
    @Mapping(source = "primaryDeptId", target = "deptId")
    @Mapping(source = "roles", target = "roleIds", qualifiedByName = "rolesToRoleIds")
    UserResponse toResponse(User user);

    /**
     * 将用户聚合根转换为用户详情响应对象
     *
     * @param user 用户聚合根
     * @return 用户详情响应对象
     */
    @Mapping(source = "userId.value", target = "userId")
    @Mapping(source = "username.value", target = "username")
    @Mapping(source = "gender.code", target = "gender")
    @Mapping(source = "gender.description", target = "genderDesc")
    @Mapping(source = "avatar.value", target = "avatar")
    @Mapping(source = "email.value", target = "email")
    @Mapping(source = "phone.value", target = "phone")
    @Mapping(source = "status.code", target = "status")
    @Mapping(source = "status.description", target = "statusDesc")
    @Mapping(source = "lastLoginIp", target = "lastLoginIp")
    @Mapping(source = "primaryDeptId", target = "deptId")
    @Mapping(source = "roles", target = "roleIds", qualifiedByName = "rolesToRoleIds")
    @Mapping(target = "deptName", ignore = true)
    @Mapping(target = "roleNames", ignore = true)
    UserDetailResponse toDetailResponse(User user);

    /**
     * 将角色集合转换为角色ID列表
     *
     * @param roles 角色集合
     * @return 角色ID列表
     */
    @Named("rolesToRoleIds")
    default List<Long> rolesToRoleIds(Set<UserRole> roles) {
        if (roles == null || roles.isEmpty()) {
            return List.of();
        }
        return roles.stream()
            .map(UserRole::getRoleId)
            .collect(Collectors.toList());
    }
}
