package io.adana.infinite.system.application.service;

import io.adana.infinite.system.application.command.*;
import io.adana.infinite.system.dto.command.*;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.dto.enums.UserStatusOperationEnum;
import io.adana.infinite.system.dto.response.UserResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户命令应用服务
 * <p>
 * CQRS命令端的应用服务门面，负责协调各个命令处理器
 * </p>
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserCommandService {

    private final UserCreateCommandHandler userCreateCommandHandler;
    private final UserUpdateCommandHandler userUpdateCommandHandler;
    private final UserDeleteCommandHandler userDeleteCommandHandler;
    private final UserPasswordChangeCommandHandler userPasswordChangeCommandHandler;
    private final UserStatusChangeCommandHandler userStatusChangeCommandHandler;


    /**
     * 创建用户
     *
     * @param command 创建用户命令
     * @return 用户响应
     */
    @Transactional(rollbackFor = Exception.class)
    public UserResponse createUser(UserCreateCommand command) {
        log.info("Creating user with command: {}", command);
        return userCreateCommandHandler.handle(command);
    }

    /**
     * 更新用户
     *
     * @param command 更新用户命令
     * @return 用户响应
     */
    @Transactional(rollbackFor = Exception.class)
    public UserResponse updateUser(UserUpdateCommand command) {
        log.info("Updating user with command: {}", command);
        return userUpdateCommandHandler.handle(command);
    }

    /**
     * 删除用户
     *
     * @param userId       用户ID
     * @param operatorId   操作者ID
     * @param operatorName 操作者名称
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long userId, Long operatorId, String operatorName) {
        log.info("Deleting user with ID: {}", userId);
        UserDeleteCommand command = new UserDeleteCommand(userId, operatorId, operatorName);
        userDeleteCommandHandler.handle(command);
    }

    /**
     * 批量删除用户
     *
     * @param userIds      用户ID列表
     * @param operatorId   操作者ID
     * @param operatorName 操作者名称
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUsers(List<Long> userIds, Long operatorId, String operatorName) {
        log.info("Batch deleting users, count: {}", userIds.size());
        UserDeleteCommand command = new UserDeleteCommand();
        command.setUserIds(userIds);
        command.setOperatorId(operatorId);
        command.setOperatorName(operatorName);
        userDeleteCommandHandler.handle(command);
    }

    /**
     * 修改密码
     *
     * @param command 密码修改命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(UserPasswordChangeCommand command) {
        log.info("Changing password for user ID: {}", command.getUserId());
        userPasswordChangeCommandHandler.handle(command);
    }

    /**
     * 重置密码
     *
     * @param userId      用户ID
     * @param newPassword 新密码
     * @param operatorId  操作者ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId, String newPassword, Long operatorId) {
        log.info("Resetting password for user ID: {}", userId);
        userPasswordChangeCommandHandler.resetPassword(userId, newPassword, operatorId);
    }

    /**
     * 变更用户状态
     *
     * @param command 状态变更命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(UserStatusChangeCommand command) {
        log.info("Changing status for user ID: {} with operation: {}", command.getUserId(), command.getOperation());
        userStatusChangeCommandHandler.handle(command);
    }

    /**
     * 启用用户
     *
     * @param userId 用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void enableUser(Long userId) {
        log.info("Enabling user ID: {}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setOperation(UserStatusOperationEnum.ENABLED);
        userStatusChangeCommandHandler.handle(command);
    }

    /**
     * 禁用用户
     *
     * @param userId 用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void disableUser(Long userId) {
        log.info("Disabling user ID: {}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setOperation(UserStatusOperationEnum.DISABLED);
        userStatusChangeCommandHandler.handle(command);
    }

    /**
     * 锁定用户
     *
     * @param userId 用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void lockUser(Long userId) {
        log.info("Locking user ID: {}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setOperation(UserStatusOperationEnum.LOCKED);
        userStatusChangeCommandHandler.handle(command);
    }

    /**
     * 解锁用户
     *
     * @param userId 用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void unlockUser(Long userId) {
        log.info("Unlocking user ID: {}", userId);
        UserStatusChangeCommand command = new UserStatusChangeCommand();
        command.setUserId(userId);
        command.setOperation(UserStatusOperationEnum.ENABLED);
        userStatusChangeCommandHandler.handle(command);
    }


}
