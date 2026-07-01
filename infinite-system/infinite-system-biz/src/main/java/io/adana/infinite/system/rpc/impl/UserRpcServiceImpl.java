package io.adana.infinite.system.rpc.impl;

import io.adana.infinite.system.api.user.UserRpcApi;
import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.application.query.UserDetailQueryHandler;
import io.adana.infinite.system.application.query.UserPageQueryHandler;
import io.adana.infinite.system.application.query.UserSimpleQueryHandler;
import io.adana.infinite.system.constant.UserConstant;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.repository.user.UserRepository;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.query.UserSimpleQuery;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.dto.response.UserPageResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.dto.response.UserSimpleResponse;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 用户 RPC 服务实现
 *
 * <p>直接注入查询处理器和 Repository，消除应用服务门面层的冗余转发。
 *
 * <p>RPC 接口仅暴露查询操作（不含命令），符合跨服务调用不应触发命令的设计原则。
 *
 * @author infinite
 * @since 1.0.0
 */
@Slf4j
@DubboService(
        version = UserConstant.SERVICE_VERSION,
        group = UserConstant.SERVICE_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class UserRpcServiceImpl implements UserRpcApi {

    private final UserDetailQueryHandler userDetailQueryHandler;
    private final UserPageQueryHandler userPageQueryHandler;
    private final UserSimpleQueryHandler userSimpleQueryHandler;
    private final UserRepository userRepository;
    private final UserResponseConverter userResponseConverter;

    // ==================== 查询操作 ====================

    @Override
    public UserDetailResponse getUserDetail(Long userId) {
        log.info("RPC call: getUserDetail, userId={}", userId);
        return userDetailQueryHandler.handle(userId);
    }

    @Override
    public UserResponse getUserByUsername(String username) {
        log.info("RPC call: getUserByUsername, username={}", username);
        Optional<User> userOptional = userRepository.findByUsername(username);
        return userOptional.map(userResponseConverter::toResponse).orElse(null);
    }

    @Override
    public UserResponse getUserByEmail(String email) {
        log.info("RPC call: getUserByEmail, email={}", email);
        Optional<User> userOptional = userRepository.findByEmail(email);
        return userOptional.map(userResponseConverter::toResponse).orElse(null);
    }

    @Override
    public UserResponse getUserByPhone(String phone) {
        log.info("RPC call: getUserByPhone, phone={}", phone);
        Optional<User> userOptional = userRepository.findByPhone(phone);
        return userOptional.map(userResponseConverter::toResponse).orElse(null);
    }

    @Override
    public List<UserResponse> getUsersByIds(List<Long> userIds) {
        log.info("RPC call: getUsersByIds, userIds={}", userIds);
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        List<User> users = userRepository.findByIds(userIds);
        return users.stream().map(userResponseConverter::toResponse).collect(Collectors.toList());
    }

    @Override
    public UserPageResponse queryUserPage(UserPageQuery query) {
        log.info("RPC call: queryUserPage");
        return userPageQueryHandler.handle(query);
    }

    @Override
    public List<UserSimpleResponse> querySimpleUserList(UserSimpleQuery query) {
        log.info("RPC call: querySimpleUserList");
        return userSimpleQueryHandler.handle(query);
    }

    @Override
    public List<UserSimpleResponse> getAllEnabledUsers() {
        log.info("RPC call: getAllEnabledUsers");
        return userSimpleQueryHandler.getAllEnabledUsers();
    }

    @Override
    public boolean usernameExists(String username) {
        log.info("RPC call: usernameExists, username={}", username);
        return userRepository.existsByUsername(username);
    }

    @Override
    public boolean emailExists(String email) {
        log.info("RPC call: emailExists, email={}", email);
        Optional<User> userOptional = userRepository.findByEmail(email);
        return userOptional.isPresent();
    }

    @Override
    public boolean phoneExists(String phone) {
        log.info("RPC call: phoneExists, phone={}", phone);
        Optional<User> userOptional = userRepository.findByPhone(phone);
        return userOptional.isPresent();
    }
}
