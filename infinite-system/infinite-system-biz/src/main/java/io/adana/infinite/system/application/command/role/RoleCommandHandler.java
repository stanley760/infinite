package io.adana.infinite.system.application.command.role;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import io.vavr.control.Try;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final DistributedIdApi distributedIdApi;

    public Long handleCreate(RoleCreateCommand command) {
        // 校验角色编码唯一性
        if (roleRepository.existsByCode(command.getCode())) {
            throw new ServerException("角色编码已存在: " + command.getCode());
        }

        Long roleId = generateId("system_role_id");
        Role role =
                Role.create(
                        new RoleId(roleId),
                        command.getCode(),
                        command.getName(),
                        command.getOperatorId(),
                        command.getOperatorName());
        role.setSort(command.getSort());
        role.setType(command.getType());
        if (command.getDataScope() != null) {
            role.setDataScope(DataScopeEnum.fromCode(command.getDataScope()));
        }
        role.setDataScopeDeptIds(command.getDataScopeDeptIds());
        role.setRemark(command.getRemark());

        roleRepository.save(role);
        log.info("[handleCreate] roleId={}, code={}", roleId, command.getCode());
        return roleId;
    }

    public void handleUpdate(RoleUpdateCommand command) {
        Role role = roleRepository.findOrThrow(new RoleId(command.getRoleId()));

        // 校验编码唯一性（排除自身）
        if (roleRepository.existsByCodeAndIdNot(role.getCode(), command.getRoleId())) {
            // 编码未变更，无需校验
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
        roleRepository.save(role);
    }

    public void handleDelete(Long roleId) {
        Role role = roleRepository.findOrThrow(new RoleId(roleId));
        role.delete(0L, "system");
        roleRepository.save(role);
    }

    public void handleBatchDelete(java.util.List<Long> roleIds) {
        for (Long roleId : roleIds) {
            roleRepository
                    .findById(new RoleId(roleId))
                    .ifPresent(
                            role -> {
                                role.delete(0L, "system");
                                roleRepository.save(role);
                            });
        }
    }

    private Long generateId(String bizTag) {
        return Try.of(() -> distributedIdApi.getNextId(bizTag))
                .map(BaseResponse::getData)
                .map(Long::valueOf)
                .getOrElseThrow(e -> new ServerException("生成分布式ID服务发生异常错误", e));
    }
}
