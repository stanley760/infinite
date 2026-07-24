package io.adana.infinite.system.application.command.user;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.dto.enums.UserStatusOperationEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 命令端 — 用户所有写操作
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserCommandHandler {

    private final UserDomainService userDomainService;
    private final UserRepository userRepository;

    // ===== 用户 CRUD =====

    public boolean handleCreate(UserCreateCommand command) {
        // 创建用户（包含用户名唯一性校验 + 密码加密，ID 由持久化层自动生成）
        User user =
                userDomainService.createUser(
                        command.getUsername(),
                        command.getPassword(),
                        command.getNickName(),
                        command.getOperatorId(),
                        command.getOperatorName());

        // 设置额外信息
        user.updateBasicInfo(
                command.getNickName(),
                command.getSex(),
                command.getEmail(),
                command.getMobile(),
                command.getRemark(),
                command.getDeptId(),
                command.getPostIds(),
                command.getOperatorId());

        boolean result = userRepository.save(user);

        log.info(
                "[handleCreate] userId={}, username={}",
                user.getUserId().getValue(),
                command.getUsername());
        return result;
    }

    public Boolean handleUpdate(UserUpdateCommand command) {
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));
        user.updateBasicInfo(
                command.getNickName(),
                command.getSex(),
                command.getEmail(),
                command.getMobile(),
                command.getRemark(),
                command.getDeptId(),
                command.getPostIds(),
                command.getOperatorId());
        return userRepository.save(user);
    }

    public void handleDelete(UserDeleteCommand command) {
        if (command.getUserIds() != null && !command.getUserIds().isEmpty()) {
            for (Long userId : command.getUserIds()) {
                userRepository
                        .findById(new UserId(userId))
                        .ifPresent(
                                user -> {
                                    user.delete(command.getOperatorId(), command.getOperatorName());
                                    userRepository.delete(user);
                                });
            }
        } else if (command.getUserId() != null) {
            User user = userRepository.findOrThrow(new UserId(command.getUserId()));
            user.delete(command.getOperatorId(), command.getOperatorName());
            userRepository.delete(user);
        }
    }

    // ===== 密码管理 =====

    public void handlePasswordChange(UserPasswordChangeCommand command) {
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));
        user.changePassword(
                command.getOldPassword(),
                command.getNewPassword(),
                userDomainService.getPasswordEncryptionService());
        userRepository.save(user);
    }

    public void handleResetPassword(Long userId, String newPassword) {
        User user = userRepository.findOrThrow(new UserId(userId));
        user.resetPassword(newPassword, userDomainService.getPasswordEncryptionService());
        userRepository.save(user);
    }

    // ===== 状态管理 =====

    public void handleStatusChange(UserStatusChangeCommand command) {
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));
        UserStatusEnum newStatus = mapOperationToStatus(command.getOperation());
        if (newStatus != null) {
            user.changeStatus(newStatus.getCode());
            userRepository.save(user);
        }
    }

    // ===== 工具方法 =====

    private UserStatusEnum mapOperationToStatus(UserStatusOperationEnum operation) {
        if (operation == null) {
            return null;
        }
        return switch (operation) {
            case ENABLED, UNLOCK -> UserStatusEnum.ENABLED;
            case DISABLED -> UserStatusEnum.DISABLED;
            case LOCKED -> UserStatusEnum.LOCKED;
        };
    }
}
