package io.adana.infinite.system.rpc.system;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.framework.common.system.permission.dto.DeptDataPermissionRespDTO;
import io.adana.infinite.system.api.permission.PermissionRpcApi;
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

    private final RoleMenuRepository roleMenuRepository;
    private final UserRoleRepository userRoleRepository;

    @Override
    public BaseResponse<Boolean> hasAnyPermissions(Long userId, String... permissions) {
        log.info("RPC call: hasAnyPermissions, userId={}, permissions={}", userId, permissions);
        return success(
                hasPermission(
                        userId,
                        permissions != null && permissions.length > 0 ? permissions[0] : null));
    }

    @Override
    public BaseResponse<Boolean> hasAnyRoles(Long userId, String... roles) {
        log.info("RPC call: hasAnyRoles, userId={}, roles={}", userId, roles);
        return success(false);
    }

    @Override
    public BaseResponse<DeptDataPermissionRespDTO> getDeptDataPermission(Long userId) {
        log.info("RPC call: getDeptDataPermission, userId={}", userId);
        return success(new DeptDataPermissionRespDTO());
    }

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
        return false;
    }
}
