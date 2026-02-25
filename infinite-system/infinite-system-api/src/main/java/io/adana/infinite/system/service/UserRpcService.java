package io.adana.infinite.system.service;

import io.adana.infinite.system.dto.command.UserBatchDeleteCommand;
import io.adana.infinite.system.dto.command.UserCreateCommand;
import io.adana.infinite.system.dto.command.UserDeleteCommand;
import io.adana.infinite.system.dto.command.UserPasswordChangeCommand;
import io.adana.infinite.system.dto.command.UserRoleAssignCommand;
import io.adana.infinite.system.dto.command.UserStatusChangeCommand;
import io.adana.infinite.system.dto.command.UserUpdateCommand;
import io.adana.infinite.system.dto.query.UserDetailQuery;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.query.UserSimpleQuery;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.dto.response.UserPageResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.dto.response.UserSimpleResponse;

import java.util.List;

/**
 * 用户 RPC 服务接口
 * <p>
 * 基于 infinite-spring-boot-starter-rpc 实现，使用 Dubbo + Feign 混合调用方式
 * </p>
 * <p>
 * 服务提供方在 infinite-system-biz 模块中使用 @DubboService 注解实现此接口
 * 服务消费方使用 @DubboReference 注解或 Feign 客户端调用此服务
 * </p>
 *
 * @author infinite
 * @since 1.0.0
 */
public interface UserRpcService {

    // ==================== 查询操作 ====================

    /**
     * 根据 ID 查询用户详情
     *
     * @param userId 用户ID
     * @return 用户详情响应
     */
    UserDetailResponse getUserDetail(Long userId);

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户响应
     */
    UserResponse getUserByUsername(String username);

    /**
     * 根据邮箱查询用户
     *
     * @param email 邮箱
     * @return 用户响应
     */
    UserResponse getUserByEmail(String email);

    /**
     * 根据手机号查询用户
     *
     * @param phone 手机号
     * @return 用户响应
     */
    UserResponse getUserByPhone(String phone);

    /**
     * 批量查询用户
     *
     * @param userIds 用户ID列表
     * @return 用户响应列表
     */
    List<UserResponse> getUsersByIds(List<Long> userIds);

    /**
     * 分页查询用户
     *
     * @param query 分页查询条件
     * @return 用户分页响应
     */
    UserPageResponse queryUserPage(UserPageQuery query);

    /**
     * 获取简单用户列表（用于下拉选择等场景）
     *
     * @param query 查询条件
     * @return 简单用户响应列表
     */
    List<UserSimpleResponse> querySimpleUserList(UserSimpleQuery query);

    /**
     * 获取所有启用的用户
     *
     * @return 启用的用户列表
     */
    List<UserSimpleResponse> getAllEnabledUsers();

    /**
     * 检查用户名是否存在
     *
     * @param username 用户名
     * @return true-存在 false-不存在
     */
    boolean usernameExists(String username);

    /**
     * 检查邮箱是否存在
     *
     * @param email 邮箱
     * @return true-存在 false-不存在
     */
    boolean emailExists(String email);

    /**
     * 检查手机号是否存在
     *
     * @param phone 手机号
     * @return true-存在 false-不存在
     */
    boolean phoneExists(String phone);

    // ==================== 命令操作 ====================

    /**
     * 创建用户
     *
     * @param command 创建用户命令
     * @return 用户响应
     */
    UserResponse createUser(UserCreateCommand command);

    /**
     * 更新用户
     *
     * @param command 更新用户命令
     * @return 用户响应
     */
    UserResponse updateUser(UserUpdateCommand command);

    /**
     * 删除用户
     *
     * @param userId 用户ID
     */
    void deleteUser(Long userId);

    /**
     * 删除用户（使用命令对象）
     *
     * @param command 删除用户命令
     */
    void deleteUser(UserDeleteCommand command);

    /**
     * 批量删除用户
     *
     * @param command 批量删除用户命令
     * @return 删除的用户数量
     */
    int batchDeleteUsers(UserBatchDeleteCommand command);

    // ==================== 密码管理 ====================

    /**
     * 修改用户密码
     *
     * @param command 修改密码命令
     */
    void changePassword(UserPasswordChangeCommand command);

    /**
     * 重置用户密码
     *
     * @param userId  用户ID
     * @param newPassword 新密码
     */
    void resetPassword(Long userId, String newPassword);

    // ==================== 状态管理 ====================

    /**
     * 变更用户状态
     *
     * @param command 状态变更命令
     */
    void changeStatus(UserStatusChangeCommand command);

    /**
     * 启用用户
     *
     * @param userId 用户ID
     */
    void enableUser(Long userId);

    /**
     * 禁用用户
     *
     * @param userId 用户ID
     */
    void disableUser(Long userId);

    /**
     * 锁定用户
     *
     * @param userId 用户ID
     */
    void lockUser(Long userId);

    /**
     * 解锁用户
     *
     * @param userId 用户ID
     */
    void unlockUser(Long userId);

    // ==================== 角色管理 ====================

    /**
     * 分配角色给用户
     *
     * @param command 角色分配命令
     */
    void assignRole(UserRoleAssignCommand command);

    /**
     * 为用户分配角色列表
     *
     * @param userId  用户ID
     * @param roleIds 角色ID列表
     */
    void assignRoles(Long userId, List<Long> roleIds);

    /**
     * 移除用户的所有角色
     *
     * @param userId 用户ID
     */
    void removeAllRoles(Long userId);

    // ==================== 统计操作 ====================

    /**
     * 获取用户总数
     *
     * @return 用户总数
     */
    long getUserCount();

    /**
     * 根据状态获取用户数量
     *
     * @param status 用户状态
     * @return 用户数量
     */
    long getUserCountByStatus(Integer status);

    /**
     * 获取部门下的用户数量
     *
     * @param deptId 部门ID
     * @return 用户数量
     */
    long getUserCountByDept(Long deptId);
}
