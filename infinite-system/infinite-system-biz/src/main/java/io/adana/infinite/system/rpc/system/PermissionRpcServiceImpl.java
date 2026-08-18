package io.adana.infinite.system.rpc.system;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.framework.common.system.permission.dto.DeptDataPermissionRespDTO;
import io.adana.infinite.system.api.permission.PermissionRpcApi;
import io.adana.infinite.system.domain.model.aggregate.Menu;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.repository.MenuRepository;
import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.util.CollectionUtils;

/**
 * 权限 RPC 服务实现
 *
 * <p>同时实现框架级 {@link PermissionCommonApi}（供 {@code @ss} 权限校验）与系统级 {@link PermissionRpcApi}。
 *
 * <p>权限校验模型： 用户 → 角色（启用） → 菜单（启用） → menu.permission 标识。 超级管理员角色（{@code SUPER_ADMIN}）直接放行所有权限。
 *
 * @author ss
 */
@Slf4j
@DubboService(
        version = RpcConstant.SYSTEM_VERSION,
        group = RpcConstant.SYSTEM_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class PermissionRpcServiceImpl implements PermissionCommonApi, PermissionRpcApi {

    /** 超级管理员角色编码，拥有该角色的用户直接通过所有权限校验 */
    private static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";

    private final RoleMenuRepository roleMenuRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final MenuRepository menuRepository;

    // ===== PermissionCommonApi =====

    @Override
    public BaseResponse<Boolean> hasAnyPermissions(Long userId, String... permissions) {
        log.info("RPC call: hasAnyPermissions, userId={}, permissions={}", userId, permissions);
        if (permissions == null || permissions.length == 0) {
            return success(false);
        }
        // 超级管理员直接放行
        if (hasSuperAdminRole(userId)) {
            return success(true);
        }
        Set<String> userPermissions = getUserPermissionStrings(userId);
        for (String permission : permissions) {
            if (userPermissions.contains(permission)) {
                return success(true);
            }
        }
        return success(false);
    }

    @Override
    public BaseResponse<Boolean> hasAnyRoles(Long userId, String... roles) {
        log.info("RPC call: hasAnyRoles, userId={}, roles={}", userId, roles);
        if (roles == null || roles.length == 0) {
            return success(false);
        }
        Set<String> userRoleCodes = getUserRoleCodes(userId);
        for (String role : roles) {
            if (userRoleCodes.contains(role)) {
                return success(true);
            }
        }
        return success(false);
    }

    @Override
    public BaseResponse<DeptDataPermissionRespDTO> getDeptDataPermission(Long userId) {
        log.info("RPC call: getDeptDataPermission, userId={}", userId);
        // todo
        return success(new DeptDataPermissionRespDTO());
    }

    // ===== PermissionRpcApi =====

    @Override
    public Set<Long> getRoleMenuIds(Long roleId) {
        log.info("RPC call: getRoleMenuIds, roleId={}", roleId);
        return roleMenuRepository.findMenuIdsByRoleId(roleId);
    }

    @Override
    public Set<Long> getUserRoleIds(Long userId) {
        log.info("RPC call: getUserRoleIds, userId={}", userId);
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(userId);
        return new HashSet<>(roleIds);
    }

    @Override
    public Set<Long> getUserIdsByRoleIds(Collection<Long> roleIds) {
        log.info("RPC call: getUserIdsByRoleIds, roleIds={}", roleIds);
        if (roleIds == null || roleIds.isEmpty()) {
            return Set.of();
        }
        Set<Long> userIds = new HashSet<>();
        for (Long roleId : roleIds) {
            userIds.addAll(userRoleRepository.findUserIdsByRoleId(roleId));
        }
        return userIds;
    }

    @Override
    public boolean hasPermission(Long userId, String permission) {
        log.info("RPC call: hasPermission, userId={}, permission={}", userId, permission);
        if (permission == null || permission.isEmpty()) {
            return false;
        }
        if (hasSuperAdminRole(userId)) {
            return true;
        }
        return getUserPermissionStrings(userId).contains(permission);
    }

    // ===== 私有方法 =====

    /** 判断用户是否拥有超级管理员角色 */
    private boolean hasSuperAdminRole(Long userId) {
        return getUserRoleCodes(userId).contains(SUPER_ADMIN_ROLE_CODE);
    }

    /** 获取用户启用角色的编码集合 */
    private Set<String> getUserRoleCodes(Long userId) {
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(userId);
        if (CollectionUtils.isEmpty(roleIds)) {
            return Set.of();
        }
        return roleRepository.findByIds(roleIds).stream()
                .filter(Role::isEnabled)
                .map(Role::getCode)
                .collect(Collectors.toSet());
    }

    /** 获取用户拥有的权限标识集合（用户→启用角色→启用菜单→menu.permission） */
    private Set<String> getUserPermissionStrings(Long userId) {
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(userId);
        if (CollectionUtils.isEmpty(roleIds)) {
            return Set.of();
        }
        List<Role> enabledRoles =
                roleRepository.findByIds(roleIds).stream().filter(Role::isEnabled).toList();
        if (enabledRoles.isEmpty()) {
            return Set.of();
        }
        Set<Long> enabledRoleIds =
                enabledRoles.stream()
                        .map(r -> r.getRoleId().getValue())
                        .collect(Collectors.toSet());
        Set<Long> menuIds = roleMenuRepository.findMenuIdsByRoleIds(enabledRoleIds);
        if (CollectionUtils.isEmpty(menuIds)) {
            return Set.of();
        }
        List<Menu> menus = menuRepository.findByIds(new ArrayList<>(menuIds));
        return menus.stream()
                .filter(Menu::isEnabled)
                .map(Menu::getPermission)
                .filter(p -> p != null && !p.isEmpty())
                .collect(Collectors.toSet());
    }
}
