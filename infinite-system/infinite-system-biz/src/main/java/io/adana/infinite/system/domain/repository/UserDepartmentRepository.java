package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.entity.UserDepartment;

import java.util.List;
import java.util.Optional;

/**
 * 用户部门仓储接口
 * <p>
 * 定义用户部门关联的持久化操作
 * </p>
 */
public interface UserDepartmentRepository {

    /**
     * 保存用户部门关联
     *
     * @param userDepartment 用户部门关联
     */
    void save(UserDepartment userDepartment);

    /**
     * 根据用户ID查找部门关联
     *
     * @param userId 用户ID
     * @return 用户部门关联
     */
    Optional<UserDepartment> findByUserId(Long userId);

    /**
     * 根据部门ID查找用户ID列表
     *
     * @param deptId 部门ID
     * @return 用户ID列表
     */
    List<Long> findUserIdsByDeptId(Long deptId);

    /**
     * 根据用户ID删除部门关联
     *
     * @param userId 用户ID
     */
    void deleteByUserId(Long userId);

    /**
     * 根据部门ID删除用户部门关联
     *
     * @param deptId 部门ID
     */
    void deleteByDeptId(Long deptId);
}
