package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.entity.UserDepartment;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.model.valueobject.*;
import io.adana.infinite.system.domain.po.UserEntity;
import io.adana.infinite.system.dto.enums.GenderEnum;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * 用户PO转换器
 *
 * <p>负责领域模型（User聚合根）与持久化对象（UserEntity）之间的转换
 *
 * @author stanley
 */
@Component
public class UserPOConverter {

    /**
     * 领域模型转PO
     *
     * @param user 用户聚合根
     * @return 用户实体
     */
    public UserEntity toEntity(User user) {
        if (user == null) {
            return null;
        }

        UserEntity entity = new UserEntity();
        entity.setId(user.getUserId().getValue());
        entity.setUserNo(user.getUserNo());
        entity.setUserName(user.getUsername().getValue());
        entity.setNickName(user.getNickName());
        entity.setPassword(user.getPassword().getHashedValue());
        entity.setGender(user.getGender().getCode());
        entity.setAvatar(user.getAvatar().getValue());
        entity.setEmail(user.getEmail().getValue());
        entity.setTelPhone(user.getPhone().getValue());
        entity.setDetailAddress(user.getDetailAddress());
        entity.setStatus(user.getStatus().getCode());
        entity.setLastLoginTime(user.getLastLoginTime());
        entity.setIpAddress(user.getLastLoginIp());
        entity.setCreateTime(user.getCreateTime());
        entity.setCreatorId(user.getCreatorId());
        entity.setUpdateTime(user.getUpdateTime());
        entity.setUpdaterId(user.getUpdaterId());
        entity.setDelFlag(user.getDelFlag());

        // 角色ID列表
        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            entity.setRoleIds(
                    user.getRoles().stream().map(UserRole::getRoleId).collect(Collectors.toList()));
        }

        // 部门ID
        Long primaryDeptId = user.getPrimaryDeptId();
        if (primaryDeptId != null) {
            entity.setDeptId(primaryDeptId);
        }

        return entity;
    }

    /**
     * PO转领域模型
     *
     * @param entity 用户实体
     * @return 用户聚合根
     */
    public User toDomain(UserEntity entity) {
        if (entity == null) {
            return null;
        }

        UserId userId = new UserId(entity.getId());
        Username username = new Username(entity.getUserName());
        Password password = new Password(entity.getPassword());
        String nickName = entity.getNickName();
        UserStatusEnum status = UserStatusEnum.fromCode(entity.getStatus());

        // 创建用户聚合根
        User user =
                User.create(
                        userId,
                        entity.getUserNo(),
                        username,
                        password,
                        nickName,
                        entity.getCreatorId() != null ? 0L : null,
                        entity.getCreatorName());

        // 设置其他属性
        user.setGender(GenderEnum.fromCode(entity.getGender()));
        user.setAvatar(new Avatar(entity.getAvatar()));
        user.setEmail(new Email(entity.getEmail()));
        user.setPhone(new Phone(entity.getTelPhone()));
        user.setDetailAddress(entity.getDetailAddress());
        user.setLastLoginTime(entity.getLastLoginTime());
        user.setLastLoginIp(entity.getIpAddress());
        user.setCreateTime(entity.getCreateTime());
        user.setUpdateTime(entity.getUpdateTime());
        user.setUpdaterId(entity.getUpdaterId());
        user.setDelFlag(entity.getDelFlag());
        user.setStatus(status);

        // 恢复角色关联
        if (entity.getRoleIds() != null && !entity.getRoleIds().isEmpty()) {
            Set<UserRole> roles =
                    entity.getRoleIds().stream()
                            .map(roleId -> new UserRole(entity.getId(), roleId))
                            .collect(Collectors.toSet());
            user.setRoles(roles);
        } else {
            user.setRoles(new HashSet<>());
        }

        // 恢复部门关联
        if (entity.getDeptId() != null) {
            UserDepartment dept = new UserDepartment(entity.getId(), entity.getDeptId(), true);
            Set<UserDepartment> departments = new HashSet<>();
            departments.add(dept);
            user.setDepartments(departments);
        } else {
            user.setDepartments(new HashSet<>());
        }

        // 清空领域事件（从数据库恢复的对象没有待发布的事件）
        user.clearDomainEvents();

        return user;
    }
}
