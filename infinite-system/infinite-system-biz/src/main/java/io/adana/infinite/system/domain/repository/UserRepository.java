package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;

import java.util.List;
import java.util.Optional;

/**
 * 用户仓储接口
 * <p>
 * 定义用户聚合根的持久化操作
 * </p>
 */
public interface UserRepository {

    /**
     * 保存用户
     *
     * @param user 用户聚合根
     * @return 保存后的用户
     */
    User save(User user);

    /**
     * 根据ID查找用户
     *
     * @param userId 用户ID
     * @return 用户聚合根
     */
    Optional<User> findById(UserId userId);

    /**
     * 根据用户名查找用户
     *
     * @param username 用户名
     * @return 用户聚合根
     */
    Optional<User> findByUsername(String username);

    /**
     * 根据邮箱查找用户
     *
     * @param email 邮箱
     * @return 用户聚合根
     */
    Optional<User> findByEmail(String email);

    /**
     * 根据手机号查找用户
     *
     * @param phone 手机号
     * @return 用户聚合根
     */
    Optional<User> findByPhone(String phone);

    /**
     * 检查用户名是否存在
     *
     * @param username 用户名
     * @return 是否存在
     */
    boolean existsByUsername(String username);

    /**
     * 检查用户名是否存在（排除指定用户）
     *
     * @param username      用户名
     * @param excludeUserId 排除的用户ID
     * @return 是否存在
     */
    boolean existsByUsernameAndIdNot(String username, Long excludeUserId);

    /**
     * 删除用户（物理删除）
     *
     * @param user 用户聚合根
     */
    void delete(User user);

    /**
     * 批量删除用户
     *
     * @param users 用户列表
     */
    void deleteBatch(List<User> users);

    /**
     * 根据ID列表查询用户
     *
     * @param userIds 用户ID列表
     * @return 用户列表
     */
    List<User> findByIds(List<Long> userIds);

    /**
     * 统计用户总数
     *
     * @return 用户总数
     */
    long count();
}
