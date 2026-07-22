package io.adana.infinite.system.api.permission;

import java.util.Collection;
import java.util.Set;

/**
 * 权限 RPC 服务接口
 *
 * <p>基于 infinite-spring-boot-starter-rpc 实现，使用 Dubbo + Feign 混合调用方式
 *
 * <p>提供跨服务的权限查询能力，用于其他模块校验用户权限或获取关联关系。
 *
 * @author infinite
 * @since 1.0.0
 */
public interface PermissionRpcApi {

    /**
     * 获取角色拥有的菜单ID集合
     *
     * @param roleId 角色ID
     * @return 菜单ID集合
     */
    Set<Long> getRoleMenuIds(Long roleId);

    /**
     * 获取用户拥有的角色ID集合
     *
     * @param userId 用户ID
     * @return 角色ID集合
     */
    Set<Long> getUserRoleIds(Long userId);

    /**
     * 获取拥有指定角色的用户ID集合
     *
     * @param roleIds 角色ID集合
     * @return 用户ID集合
     */
    Set<Long> getUserIdsByRoleIds(Collection<Long> roleIds);

    /**
     * 校验用户是否拥有指定权限
     *
     * @param userId 用户ID
     * @param permission 权限标识
     * @return true-拥有 false-不拥有
     */
    boolean hasPermission(Long userId, String permission);
}
