package io.adana.infinite.system.application.service;

import io.adana.infinite.system.application.query.*;
import io.adana.infinite.system.dto.query.*;
import io.adana.infinite.system.dto.response.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户查询应用服务
 * <p>
 * CQRS查询端的应用服务门面，负责协调各个查询处理器
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserQueryService {

    private final UserPageQueryHandler userPageQueryHandler;
    private final UserDetailQueryHandler userDetailQueryHandler;
    private final UserSimpleQueryHandler userSimpleQueryHandler;

    /**
     * 分页查询用户
     *
     * @param query 分页查询条件
     * @return 分页响应
     */
    public UserPageResponse queryUserPage(UserPageQuery query) {
        log.info("Querying user page with query: {}", query);
        return userPageQueryHandler.handle(query);
    }

    /**
     * 根据用户ID查询用户详情
     *
     * @param userId 用户ID
     * @return 用户详情响应
     */
    public UserDetailResponse queryUserDetail(Long userId) {
        log.info("Querying user detail with ID: {}", userId);
        return userDetailQueryHandler.handle(userId);
    }

    /**
     * 查询简单用户列表（用于下拉选项）
     *
     * @param query 查询条件
     * @return 简单用户列表
     */
    public List<UserSimpleResponse> querySimpleUserList(UserSimpleQuery query) {
        log.info("Querying simple user list with query: {}", query);
        return userSimpleQueryHandler.handle(query);
    }

    /**
     * 获取所有启用的用户简单列表
     *
     * @return 用户简单列表
     */
    public List<UserSimpleResponse> queryAllEnabledUsers() {
        log.info("Querying all enabled users");
        return userSimpleQueryHandler.getAllEnabledUsers();
    }
}
