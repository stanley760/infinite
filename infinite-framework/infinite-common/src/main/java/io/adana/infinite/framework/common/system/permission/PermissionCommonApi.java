package io.adana.infinite.framework.common.system.permission;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.permission.dto.DeptDataPermissionRespDTO;
import java.util.Collection;
import java.util.Set;

public interface PermissionCommonApi {

    BaseResponse<Boolean> hasAnyPermissions(Long userId, String... permissions);

    BaseResponse<Boolean> hasAnyRoles(Long userId, String... roles);

    BaseResponse<DeptDataPermissionRespDTO> getDeptDataPermission(Long userId);

    /**
     * 获取角色拥有的菜单ID集合
     *
     * @param roleId 角色ID
     * @return 菜单ID集合
     */
    BaseResponse<Set<Long>> getRoleMenuIds(Long roleId);

    /**
     * 获取用户拥有的角色ID集合
     *
     * @param userId 用户ID
     * @return 角色ID集合
     */
    BaseResponse<Set<Long>> getUserRoleIds(Long userId);

    /**
     * 获取拥有指定角色的用户ID集合
     *
     * @param roleIds 角色ID集合
     * @return 用户ID集合
     */
    BaseResponse<Set<Long>> getUserIdsByRoleIds(Collection<Long> roleIds);

    /**
     * 校验用户是否拥有指定权限
     *
     * @param userId 用户ID
     * @param permission 权限标识
     * @return true-拥有 false-不拥有
     */
    BaseResponse<Boolean> hasPermission(Long userId, String permission);
}
