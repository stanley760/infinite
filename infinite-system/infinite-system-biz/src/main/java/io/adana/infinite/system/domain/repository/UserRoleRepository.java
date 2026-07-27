package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.entity.UserRole;
import java.util.List;

/**
 * 用户角色仓储接口
 *
 * <p>定义用户角色关联的持久化操作
 *
 * @author stanley
 */
public interface UserRoleRepository {

    /**
     * 保存用户角色关联
     *
     * @param userRole 用户角色关联
     */
    Boolean save(UserRole userRole);

    /**
     * 批量保存用户角色关联
     *
     * @param userRoles 用户角色关联列表
     */
    void saveBatch(List<UserRole> userRoles);

    /**
     * 根据用户ID查找角色ID列表
     *
     * @param userId 用户ID
     * @return 角色ID列表
     */
    List<Long> findRoleIdsByUserId(Long userId);

    /**
     * 根据用户ID删除角色关联
     *
     * @param userId 用户ID
     */
    Boolean deleteByUserId(Long userId);

    /**
     * 根据角色ID查找用户ID列表
     *
     * @param roleId 角色ID
     * @return 用户ID列表
     */
    List<Long> findUserIdsByRoleId(Long roleId);

    /**
     * 根据角色ID删除用户角色关联
     *
     * @param roleId 角色ID
     */
    Boolean deleteByRoleId(Long roleId);
}
