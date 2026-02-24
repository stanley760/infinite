package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.domain.po.UserDeptEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户部门关联Mapper接口
 */
@Mapper
public interface UserDepartmentMapper extends BaseMapper<UserDeptEntity> {

    /**
     * 根据用户ID查询部门关联
     *
     * @param userId 用户ID
     * @return 用户部门关联实体
     */
    UserDeptEntity selectByUserId(@Param("userId") Long userId);

    /**
     * 根据部门ID查询用户ID列表
     *
     * @param deptId 部门ID
     * @return 用户ID列表
     */
    List<Long> selectUserIdsByDeptId(@Param("deptId") Long deptId);

    /**
     * 根据用户ID删除关联
     *
     * @param userId 用户ID
     * @return 影响行数
     */
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 根据部门ID删除关联
     *
     * @param deptId 部门ID
     * @return 影响行数
     */
    int deleteByDeptId(@Param("deptId") Long deptId);
}
