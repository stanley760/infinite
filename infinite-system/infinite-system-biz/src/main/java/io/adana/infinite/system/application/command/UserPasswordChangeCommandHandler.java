package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import io.adana.infinite.system.dto.command.UserPasswordChangeCommand;
import java.text.MessageFormat;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户密码修改命令处理器
 *
 * <p>CQRS命令端 - 处理用户密码修改命令
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserPasswordChangeCommandHandler {

    private final UserRepository userRepository;
    private final PasswordEncryptionService passwordEncryptionService;

    /**
     * 处理密码修改命令
     *
     * @param command 密码修改命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UserPasswordChangeCommand command) {
        log.info("Changing password for user ID: {}", command.getUserId());

        // 1. 查找用户
        UserId userId = new UserId(command.getUserId());
        User user =
                userRepository
                        .findById(userId)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                MessageFormat.format(
                                                        UserDomainException.USER_NOT_FOUND_ERROR
                                                                .getMsg(),
                                                        command.getUserId()),
                                                UserDomainException.USER_NOT_FOUND_ERROR
                                                        .getCode()));

        // 2. 修改密码
        user.changePassword(
                command.getOldPassword(), command.getNewPassword(), passwordEncryptionService);

        // 3. 保存用户
        userRepository.save(user);

        log.info("Password changed successfully for user ID: {}", command.getUserId());
    }

    /**
     * 重置密码（管理员操作）
     *
     * @param userId 用户ID
     * @param newPassword 新密码
     * @param operatorId 操作者ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId, String newPassword, Long operatorId) {
        log.info("Resetting password for user ID: {}", userId);

        UserId uid = new UserId(userId);
        User user =
                userRepository
                        .findById(uid)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                MessageFormat.format(
                                                        UserDomainException.USER_NOT_FOUND_ERROR
                                                                .getMsg(),
                                                        userId),
                                                UserDomainException.USER_NOT_FOUND_ERROR
                                                        .getCode()));

        // 重置密码
        user.resetPassword(newPassword, passwordEncryptionService);
        user.setUpdaterId(operatorId);
        userRepository.save(user);

        log.info("Password reset successfully for user ID: {}", userId);
    }
}
