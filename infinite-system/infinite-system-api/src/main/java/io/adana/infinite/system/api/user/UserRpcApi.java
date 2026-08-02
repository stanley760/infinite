package io.adana.infinite.system.api.user;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.query.UserSimpleQuery;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.dto.response.UserSimpleResponse;
import java.util.List;

/**
 * 用户 RPC 服务接口
 *
 * <p>基于 infinite-spring-boot-starter-rpc 实现，使用 Dubbo + Feign 混合调用方式
 *
 * <p>服务提供方在 infinite-system-biz 模块中使用 @DubboService 注解实现此接口 服务消费方使用 @DubboReference 注解或 Feign
 * 客户端调用此服务
 *
 * @author infinite
 * @since 1.0.0
 */
public interface UserRpcApi {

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
    PageResult<UserResponse> queryUserPage(UserPageQuery query);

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
}
