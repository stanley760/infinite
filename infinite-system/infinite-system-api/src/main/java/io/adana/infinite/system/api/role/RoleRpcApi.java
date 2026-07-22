package io.adana.infinite.system.api.role;

import io.adana.infinite.system.dto.response.RoleResponse;
import io.adana.infinite.system.dto.response.RoleSimpleResponse;
import java.util.Collection;
import java.util.List;

/**
 * 角色 RPC 服务接口
 *
 * <p>基于 infinite-spring-boot-starter-rpc 实现，使用 Dubbo + Feign 混合调用方式
 *
 * <p>RPC 接口仅暴露查询操作和校验操作，符合跨服务调用不应触发命令的设计原则。
 *
 * @author infinite
 * @since 1.0.0
 */
public interface RoleRpcApi {

    /**
     * 根据角色ID查询角色
     *
     * @param roleId 角色ID
     * @return 角色响应
     */
    RoleResponse getRoleById(Long roleId);

    /**
     * 根据角色ID集合查询角色列表
     *
     * @param roleIds 角色ID集合
     * @return 角色响应列表
     */
    List<RoleResponse> getRoleListByIds(Collection<Long> roleIds);

    /**
     * 获取所有启用角色的精简列表
     *
     * @return 角色精简响应列表
     */
    List<RoleSimpleResponse> getSimpleRoleList();

    /**
     * 校验角色集合是否合法（存在且启用）
     *
     * @param roleIds 角色ID集合
     * @return true-合法 false-不合法
     */
    boolean validRoleList(Collection<Long> roleIds);
}
