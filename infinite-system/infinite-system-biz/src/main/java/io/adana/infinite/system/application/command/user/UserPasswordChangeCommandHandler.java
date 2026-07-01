package io.adana.infinite.system.application.command.user;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.user.UserRepository;
import io.adana.infinite.system.domain.service.PasswordEncryptionService;
import io.adana.infinite.system.application.command.UserPasswordChangeCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 用户密码修改命令处理器
 *
 * <p>CQRS命令端 - 处理用户密码修改命令
 *
 * @author stanley
 */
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
    public void handle(UserPasswordChangeCommand command) {
        // 1. 查找用户
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));

        // 2. 修改密码
        user.changePassword(
                command.getOldPassword(), command.getNewPassword(), passwordEncryptionService);

        // 3. 保存用户
        userRepository.save(user);
    }

    /**
     * 重置密码（管理员操作）
     *
     * @param userId 用户ID
     * @param newPassword 新密码
     * @param operatorId 操作者ID
     */
    public void resetPassword(Long userId, String newPassword, Long operatorId) {
        // 1. 查找用户
        User user = userRepository.findOrThrow(new UserId(userId));

        // 2. 重置密码
        user.resetPassword(newPassword, passwordEncryptionService);
        user.setUpdaterId(operatorId);

        // 3. 保存用户
        userRepository.save(user);
    }
}
