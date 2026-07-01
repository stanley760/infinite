package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.po.user.UserEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户Mapper接口
 *
 * <p>使用MyBatis-Flex的BaseMapper提供基础CRUD操作
 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {

    /**
     * 根据用户名查询用户
     *
     * @param userName 用户名
     * @return 用户实体
     */
    UserEntity selectByUserName(@Param("userName") String userName);

    /**
     * 根据邮箱查询用户
     *
     * @param email 邮箱
     * @return 用户实体
     */
    UserEntity selectByEmail(@Param("email") String email);

    /**
     * 根据手机号查询用户
     *
     * @param telPhone 手机号
     * @return 用户实体
     */
    UserEntity selectByTelPhone(@Param("telPhone") String telPhone);

    /**
     * 检查用户名是否存在
     *
     * @param userName 用户名
     * @return 是否存在
     */
    boolean existsByUserName(@Param("userName") String userName);

    /**
     * 检查用户名是否存在（排除指定用户）
     *
     * @param userName 用户名
     * @param excludeId 排除的用户ID
     * @return 是否存在
     */
    boolean existsByUserNameAndIdNot(
            @Param("userName") String userName, @Param("excludeId") Long excludeId);

    /**
     * 批量逻辑删除用户
     *
     * @param userIds 用户ID列表
     * @return 影响行数
     */
    int deleteBatchByIds(@Param("userIds") List<Long> userIds);

    /**
     * 根据部门ID查询用户ID列表
     *
     * @param deptId 部门ID
     * @return 用户ID列表
     */
    List<Long> selectUserIdsByDeptId(@Param("deptId") Long deptId);
}
