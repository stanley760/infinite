package io.adana.infinite.system.application.command.role;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.RoleDomainException;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import io.adana.infinite.system.dto.enums.RoleTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Component;

/**
 * CQRS 命令端 — 角色写操作
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleCommandHandler {

    private final RoleRepository roleRepository;
    private final io.adana.infinite.system.application.command.tenant.SystemTenantPolicy
            systemTenantPolicy;

    public Long handleCreate(RoleCreateCommand command) {
        // 校验角色编码唯一性
        if (roleRepository.existsByCode(command.getCode())) {
            throw new ServerException("角色编码已存在: " + command.getCode());
        }

        // 系统保留项：系统管理员编码（SUPER_ADMIN）与「系统内置」类型只能由系统租户的成员创建。
        // 系统管理员会跳过全部权限校验，普通租户若能自建该角色并分配给自己，就能绕过租户套餐的菜单范围。
        if (!systemTenantPolicy.isSystemTenantMember()) {
            if (Role.SUPER_ADMIN_CODE.equalsIgnoreCase(command.getCode())) {
                throw RoleDomainException.ROLE_CODE_RESERVED.toException();
            }
            if (RoleTypeEnum.SYSTEM.getType().equals(command.getType())) {
                throw RoleDomainException.ROLE_TYPE_NOT_ALLOWED.toException();
            }
        }

        // 角色ID 由持久化层自动生成
        Role role = Role.create(command.getCode(), command.getName());
        role.setSort(command.getSort());
        role.setType(ObjectUtils.getIfNull(command.getType(), RoleTypeEnum.CUSTOM.getType()));
        if (command.getDataScope() != null) {
            role.setDataScope(DataScopeEnum.fromCode(command.getDataScope()));
        }
        role.setDataScopeDeptIds(command.getDataScopeDeptIds());
        role.setRemark(command.getRemark());

        roleRepository.save(role);
        log.info(
                "[handleCreate] roleId={}, code={}",
                role.getRoleId().getValue(),
                command.getCode());
        return role.getRoleId().getValue();
    }

    public Boolean handleUpdate(RoleUpdateCommand command) {
        Role role = roleRepository.findOrThrow(new RoleId(command.getRoleId()));

        // 校验编码唯一性（排除自身）
        if (roleRepository.existsByCodeAndIdNot(role.getCode(), command.getRoleId())) {
            throw new ServerException("角色id:" + command.getRoleId() + "未找到,确认是否正确");
        }

        role.changeName(command.getName());
        role.setSort(command.getSort());
        if (command.getDataScope() != null) {
            role.changeDataScope(
                    DataScopeEnum.fromCode(command.getDataScope()), command.getDataScopeDeptIds());
        }
        if (command.getStatus() != null) {
            role.changeStatus(command.getStatus());
        }
        role.setRemark(command.getRemark());
        return roleRepository.save(role);
    }

    public void handleDelete(Long roleId) {
        Role role = roleRepository.findOrThrow(new RoleId(roleId));
        role.delete();
        roleRepository.delete(role);
    }

    public void handleBatchDelete(java.util.List<Long> roleIds) {
        for (Long roleId : roleIds) {
            roleRepository
                    .findById(new RoleId(roleId))
                    .ifPresent(
                            role -> {
                                role.delete();
                                roleRepository.save(role);
                            });
        }
    }
}
