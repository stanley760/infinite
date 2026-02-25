package io.adana.infinite.system.rpc.impl;

import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.application.service.UserCommandService;
import io.adana.infinite.system.application.service.UserQueryService;
import io.adana.infinite.system.constant.UserConstant;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.command.*;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.query.UserSimpleQuery;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.dto.response.UserPageResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.dto.response.UserSimpleResponse;
import io.adana.infinite.system.service.UserRpcService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户 RPC 服务实现
 * <p>
 * 使用 @DubboService 注解将服务暴露为 Dubbo 服务
 * 服务版本: 1.0.0
 * 服务分组: default
 * </p>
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
        loadbalance = LoadbalanceRules.ROUND_ROBIN
)
@RequiredArgsConstructor
public class UserRpcServiceImpl implements UserRpcService {

    private final UserCommandService userCommandService;
    private final UserQueryService userQueryService;
    private final UserRepository userRepository;
    private final UserResponseConverter userResponseConverter;

    // ==================== 查询操作 ====================

    @Override
    public UserDetailResponse getUserDetail(Long userId) {
        log.info("RPC call: getUserDetail, userId={}", userId);
        return userQueryService.queryUserDetail(userId);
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
        return users.stream()
                .map(userResponseConverter::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public UserPageResponse queryUserPage(UserPageQuery query) {
        log.info("RPC call: queryUserPage");
        return userQueryService.queryUserPage(query);
    }

    @Override
    public List<UserSimpleResponse> querySimpleUserList(UserSimpleQuery query) {
        log.info("RPC call: querySimpleUserList");
        return userQueryService.querySimpleUserList(query);
    }

    @Override
    public List<UserSimpleResponse> getAllEnabledUsers() {
        log.info("RPC call: getAllEnabledUsers");
        return userQueryService.queryAllEnabledUsers();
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

    // ==================== 命令操作 ====================

    @Override
    public UserResponse createUser(io.adana.infinite.system.dto.command.UserCreateCommand command) {
        log.info("RPC call: createUser, username={}", command.getUsername());
        return userCommandService.createUser(command);
    }

    @Override
    public UserResponse updateUser(UserUpdateCommand command) {
        log.info("RPC call: updateUser, userId={}", command.getUserId());
        return userCommandService.updateUser(command);
    }

    @Override
    public void deleteUser(Long userId) {
        log.info("RPC call: deleteUser, userId={}", userId);
        userCommandService.deleteUser(userId, null, null);
    }

    @Override
    public void deleteUser(UserDeleteCommand command) {
        log.info("RPC call: deleteUser with command, userId={}", command.getUserId());
        userCommandService.deleteUser(command.getUserId(), command.getOperatorId(), command.getOperatorName());
    }

    @Override
    public int batchDeleteUsers(UserBatchDeleteCommand command) {
        log.info("RPC call: batchDeleteUsers, count={}", command.getUserIds().size());
        userCommandService.deleteUsers(command.getUserIds(), command.getOperatorId(), command.getOperatorName());
        return command.getUserIds().size();
    }

    // ==================== 密码管理 ====================

    @Override
    public void changePassword(UserPasswordChangeCommand command) {
        log.info("RPC call: changePassword, userId={}", command.getUserId());
        userCommandService.changePassword(command);
    }

    @Override
    public void resetPassword(Long userId, String newPassword) {
        log.info("RPC call: resetPassword, userId={}", userId);
        userCommandService.resetPassword(userId, newPassword, null);
    }

    // ==================== 状态管理 ====================

    @Override
    public void changeStatus(UserStatusChangeCommand command) {
        log.info("RPC call: changeStatus, userId={}, status={}", command.getUserId(), command.getStatus());
        userCommandService.changeStatus(command);
    }

    @Override
    public void enableUser(Long userId) {
        log.info("RPC call: enableUser, userId={}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setStatus(UserStatusEnum.ENABLED.getCode());
        userCommandService.changeStatus(command);
    }

    @Override
    public void disableUser(Long userId) {
        log.info("RPC call: disableUser, userId={}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setStatus(UserStatusEnum.DISABLED.getCode());
        userCommandService.changeStatus(command);
    }

    @Override
    public void lockUser(Long userId) {
        log.info("RPC call: lockUser, userId={}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setStatus(UserStatusEnum.LOCKED.getCode());
        userCommandService.changeStatus(command);
    }

    @Override
    public void unlockUser(Long userId) {
        log.info("RPC call: unlockUser, userId={}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setStatus(UserStatusEnum.ENABLED.getCode());
        userCommandService.changeStatus(command);
    }

    // ==================== 角色管理 ====================

    @Override
    public void assignRole(UserRoleAssignCommand command) {
        log.info("RPC call: assignRole, userId={}, roleIds={}", command.getUserId(), command.getRoleIds());
        userCommandService.assignRole(command.getUserId(), command.getRoleIds(), command.getOperatorId());
    }

    @Override
    public void assignRoles(Long userId, List<Long> roleIds) {
        log.info("RPC call: assignRoles, userId={}, roleIds={}", userId, roleIds);
        userCommandService.assignRole(userId, roleIds, null);
    }

    @Override
    public void removeAllRoles(Long userId) {
        log.info("RPC call: removeAllRoles, userId={}", userId);
        userCommandService.assignRole(userId, new ArrayList<>(), null);
    }

    // ==================== 统计操作 ====================

    @Override
    public long getUserCount() {
        log.info("RPC call: getUserCount");
        return userRepository.count();
    }

    @Override
    public long getUserCountByStatus(Integer status) {
        log.info("RPC call: getUserCountByStatus, status={}", status);
        // 需要在 UserRepository 中添加此方法，这里先返回默认值
        // TODO: 在 UserRepository 接口中添加 countByStatus 方法
        return userRepository.count();
    }

    @Override
    public long getUserCountByDept(Long deptId) {
        log.info("RPC call: getUserCountByDept, deptId={}", deptId);
        // 需要在 UserRepository 中添加此方法，这里先返回默认值
        // TODO: 在 UserRepository 接口中添加 countByDeptId 方法
        return userRepository.count();
    }
}
