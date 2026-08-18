package io.adana.infinite.system.application.command.permission;

import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.entity.RoleMenu;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS 命令端 — 权限写操作
 *
 * <p>管理角色-菜单关联、用户-角色关联、角色数据权限等权限分配操作。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionCommandHandler {

    private final RoleRepository roleRepository;
    private final RoleMenuRepository roleMenuRepository;
    private final UserRoleRepository userRoleRepository;
    private final TenantQueryHandler tenantQueryHandler;

    /** 赋予角色菜单 */
    @Transactional(rollbackFor = Exception.class)
    public Boolean handleAssignRoleMenu(RoleMenuAssignCommand command) {
        // 1. 多租户场景：过滤掉超出当前租户套餐的菜单，防止越权分配
        tenantQueryHandler.handleTenantMenu(
                allowedMenuIds ->
                        command.getMenuIds().removeIf(menuId -> !allowedMenuIds.contains(menuId)));

        // 2. 先删后插策略同步角色-菜单关联
        Boolean delete = roleMenuRepository.deleteByRoleId(command.getRoleId());
        if (command.getMenuIds() != null && !command.getMenuIds().isEmpty()) {
            List<RoleMenu> roleMenus = new ArrayList<>();
            for (Long menuId : command.getMenuIds()) {
                roleMenus.add(new RoleMenu(command.getRoleId(), menuId));
            }
            delete = roleMenuRepository.saveBatch(roleMenus);
        }
        log.info(
                "[handleAssignRoleMenu] roleId={}, menuIds={}",
                command.getRoleId(),
                command.getMenuIds());
        return delete;
    }

    /** 赋予角色数据权限 */
    public Boolean handleAssignRoleDataScope(RoleDataScopeAssignCommand command) {
        Role role =
                roleRepository.findOrThrow(
                        new io.adana.infinite.system.domain.model.valueobject.RoleId(
                                command.getRoleId()));
        role.changeDataScope(
                DataScopeEnum.fromCode(command.getDataScope()), command.getDataScopeDeptIds());
        Boolean save = roleRepository.save(role);
        log.info(
                "[handleAssignRoleDataScope] roleId={}, dataScope={}",
                command.getRoleId(),
                command.getDataScope());
        return save;
    }

    /** 赋予用户角色 */
    @Transactional(rollbackFor = Exception.class)
    public Boolean handleAssignUserRole(UserRoleAssignCommand command) {
        // 先删后插策略同步用户-角色关联
        Boolean result = userRoleRepository.deleteByUserId(command.getUserId());
        if (command.getRoleIds() != null && !command.getRoleIds().isEmpty()) {
            for (Long roleId : command.getRoleIds()) {
                result = userRoleRepository.save(new UserRole(command.getUserId(), roleId));
            }
        }
        log.info(
                "[handleAssignUserRole] userId={}, roleIds={}",
                command.getUserId(),
                command.getRoleIds());
        return result;
    }
}
