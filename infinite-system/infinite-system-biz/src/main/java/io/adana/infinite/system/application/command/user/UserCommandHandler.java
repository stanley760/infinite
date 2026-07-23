package io.adana.infinite.system.application.command.user;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.dto.enums.UserStatusOperationEnum;
import io.adana.infinite.system.dto.response.UserResponse;
import io.vavr.control.Try;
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
    private final DistributedIdApi distributedIdApi;

    // ===== 用户 CRUD =====

    public UserResponse handleCreate(UserCreateCommand command) {
        Long userId = generateId("system_user_id");
        UserId userIdObj = new UserId(userId);

        // 创建用户（包含用户名唯一性校验 + 密码加密）
        User user =
                userDomainService.createUser(
                        userIdObj,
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

        User save = userRepository.save(user);

        // TODO: convert to response via converter
        log.info("[handleCreate] userId={}, username={}", userId, command.getUsername());
        return null;
    }

    public UserResponse handleUpdate(UserUpdateCommand command) {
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
        userRepository.save(user);
        // TODO: convert to response
        return null;
    }

    public void handleDelete(UserDeleteCommand command) {
        if (command.getUserIds() != null && !command.getUserIds().isEmpty()) {
            for (Long userId : command.getUserIds()) {
                userRepository
                        .findById(new UserId(userId))
                        .ifPresent(
                                user -> {
                                    user.delete(command.getOperatorId(), command.getOperatorName());
                                    userRepository.save(user);
                                });
            }
        } else if (command.getUserId() != null) {
            User user = userRepository.findOrThrow(new UserId(command.getUserId()));
            user.delete(command.getOperatorId(), command.getOperatorName());
            userRepository.save(user);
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

    private Long generateId(String bizTag) {
        return Try.of(() -> distributedIdApi.getNextId(bizTag))
                .map(BaseResponse::getData)
                .map(Long::valueOf)
                .getOrElseThrow(e -> new ServerException("生成分布式ID服务发生异常错误", e));
    }

    private UserStatusEnum mapOperationToStatus(UserStatusOperationEnum operation) {
        if (operation == null) {
            return null;
        }
        return switch (operation) {
            case ENABLED -> UserStatusEnum.ENABLED;
            case DISABLED -> UserStatusEnum.DISABLED;
            case LOCKED -> UserStatusEnum.LOCKED;
            case UNLOCK -> UserStatusEnum.ENABLED;
        };
    }
}
