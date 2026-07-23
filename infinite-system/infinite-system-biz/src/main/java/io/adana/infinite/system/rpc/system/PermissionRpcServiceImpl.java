package io.adana.infinite.system.rpc.system;

import io.adana.infinite.system.api.permission.PermissionRpcApi;
import io.adana.infinite.system.constant.UserConstant;
import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 权限 RPC 服务实现
 *
 * <p>提供跨服务的权限查询能力，用于其他模块校验用户权限或获取关联关系。
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = UserConstant.SERVICE_VERSION,
        group = UserConstant.SERVICE_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class PermissionRpcServiceImpl implements PermissionRpcApi {

    private final RoleMenuRepository roleMenuRepository;
    private final UserRoleRepository userRoleRepository;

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
            List<Long> usersForRole = userRoleRepository.findUserIdsByRoleId(roleId);
            userIds.addAll(usersForRole);
        }
        return userIds;
    }

    @Override
    public boolean hasPermission(Long userId, String permission) {
        log.info("RPC call: hasPermission, userId={}, permission={}", userId, permission);
        // TODO: 实现基于用户角色 → 角色菜单 → 菜单权限标识的权限校验链路
        return false;
    }
}
