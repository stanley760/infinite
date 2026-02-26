package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;

import java.util.List;
import java.util.Optional;

/**
 * 角色仓储接口
 * <p>
 * 定义角色聚合根的持久化操作
 * </p>
 */
public interface RoleRepository {

    /**
     * 保存角色
     *
     * @param role 角色聚合根
     * @return 保存后的角色
     */
    Role save(Role role);

    /**
     * 根据ID查找角色
     *
     * @param roleId 角色ID
     * @return 角色聚合根
     */
    Optional<Role> findById(RoleId roleId);

    /**
     * 根据角色编码查找角色
     *
     * @param roleCode 角色编码
     * @return 角色聚合根
     */
    Optional<Role> findByRoleCode(String roleCode);

    /**
     * 检查角色编码是否存在
     *
     * @param roleCode 角色编码
     * @return 是否存在
     */
    boolean existsByRoleCode(String roleCode);

    /**
     * 检查角色编码是否存在（排除指定角色）
     *
     * @param roleCode    角色编码
     * @param excludeRoleId 排除的角色ID
     * @return 是否存在
     */
    boolean existsByRoleCodeAndIdNot(String roleCode, Long excludeRoleId);

    /**
     * 查询所有启用的角色
     *
     * @return 角色列表
     */
    List<Role> findAllEnabled();

    /**
     * 查询角色及其所有父角色（支持权限继承）
     *
     * @param roleId 角色ID
     * @return 角色列表（包含父角色）
     */
    List<Role> findWithParents(Long roleId);

    /**
     * 查询角色及其所有子角色
     *
     * @param roleId 角色ID
     * @return 角色列表（包含子角色）
     */
    List<Role> findWithChildren(Long roleId);

    /**
     * 根据ID列表查询角色
     *
     * @param roleIds 角色ID列表
     * @return 角色列表
     */
    List<Role> findByIds(List<Long> roleIds);

    /**
     * 删除角色（物理删除）
     *
     * @param role 角色聚合根
     */
    void delete(Role role);

    /**
     * 批量删除角色
     *
     * @param roles 角色列表
     */
    void deleteBatch(List<Role> roles);

    /**
     * 统计角色总数
     *
     * @return 角色总数
     */
    long count();
}
