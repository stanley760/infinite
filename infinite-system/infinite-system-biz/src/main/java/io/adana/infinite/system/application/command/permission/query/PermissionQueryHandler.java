package io.adana.infinite.system.application.command.permission.query;

import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — 权限读操作
 *
 * <p>查询端直接使用 Repository，绕过领域模型以提升读取性能。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionQueryHandler {

    private final RoleMenuRepository roleMenuRepository;
    private final UserRoleRepository userRoleRepository;

    /** 获取角色拥有的菜单ID集合 */
    public Set<Long> getRoleMenuIds(Long roleId) {
        return roleMenuRepository.findMenuIdsByRoleId(roleId);
    }

    /** 获取用户拥有的角色ID集合 */
    public Set<Long> getUserRoleIds(Long userId) {
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(userId);
        return Set.copyOf(roleIds);
    }
}
