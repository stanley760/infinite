package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.po.PermissionEntity;

import java.util.List;
import java.util.Optional;

/**
 * 权限仓储接口
 * <p>
 * 定义权限的持久化操作
 * </p>
 */
public interface PermissionRepository {

    /**
     * 保存权限
     *
     * @param permission 权限实体
     * @return 保存后的权限
     */
    PermissionEntity save(PermissionEntity permission);

    /**
     * 根据ID查找权限
     *
     * @param permissionId 权限ID
     * @return 权限实体
     */
    Optional<PermissionEntity> findById(Long permissionId);

    /**
     * 根据权限编码查找权限
     *
     * @param permissionCode 权限编码
     * @return 权限实体
     */
    Optional<PermissionEntity> findByPermissionCode(String permissionCode);

    /**
     * 根据权限类型查找权限
     *
     * @param permissionType 权限类型
     * * @return 权限列表
     */
    List<PermissionEntity> findByPermissionType(Integer permissionType);

    /**
     * 检查权限编码是否存在
     *
     * @param permissionCode 权限编码
     * @return 是否存在
     */
    boolean existsByPermissionCode(String permissionCode);

    /**
     * 检查权限编码是否存在（排除指定权限）
     *
     * @param permissionCode 权限编码
     * @param excludeId     排除的权限ID
     * @return 是否存在
     */
    boolean existsByPermissionCodeAndIdNot(String permissionCode, Long excludeId);

    /**
     * 根据用户ID查询权限列表（包含所有角色权限）
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    List<PermissionEntity> findByUserId(Long userId);

    /**
     * 根据角色ID查询权限列表
     *
     * @param roleId 角色ID
     * @return 权限列表
     */
    List<PermissionEntity> findByRoleId(Long roleId);

    /**
     * 根据角色ID列表查询权限列表
     *
     * @param roleIds 角色ID列表
     * @return 权限列表
     */
    List<PermissionEntity> findByRoleIds(List<Long> roleIds);

    /**
     * 根据菜单ID查询权限列表
     *
     * @param menuId 菜单ID
     * @return 权限列表
     */
    List<PermissionEntity> findByMenuId(Long menuId);

    /**
     * 根据资源路径和HTTP方法查询权限
     *
     * @param resourcePath 资源路径
     * @param httpMethod   HTTP方法
     * @return 权限列表
     */
    List<PermissionEntity> findByResourcePathAndHttpMethod(String resourcePath, String httpMethod);

    /**
     * 检查用户是否拥有指定权限
     *
     * @param userId        用户ID
     * @param permissionCode 权限编码
     * @return 是否拥有权限
     */
    boolean hasPermission(Long userId, String permissionCode);

    /**
     * 检查用户是否拥有任意指定权限
     *
     * @param userId         用户ID
     * @param permissionCodes 权限编码列表
     * @return 是否拥有任意权限
     */
    boolean hasAnyPermission(Long userId, List<String> permissionCodes);

    /**
     * 检查用户是否拥有所有指定权限
     *
     * @param userId         用户ID
     * @param permissionCodes 权限编码列表
     * @return 是否拥有所有权限
     */
    boolean hasAllPermissions(Long userId, List<String> permissionCodes);

    /**
     * 获取用户的所有权限编码
     *
     * @param userId 用户ID
     * @return 权限编码列表
     */
    List<String> getUserPermissionCodes(Long userId);

    /**
     * 根据ID列表查询权限
     *
     * @param permissionIds 权限ID列表
     * @return 权限列表
     */
    List<PermissionEntity> findByIds(List<Long> permissionIds);

    /**
     * 删除权限（物理删除）
     *
     * @param permission 权限实体
     */
    void delete(PermissionEntity permission);

    /**
     * 批量删除权限
     *
     * @param permissions 权限列表
     */
    void deleteBatch(List<PermissionEntity> permissions);

    /**
     * 统计权限总数
     *
     * @return 权限总数
     */
    long count();
}
