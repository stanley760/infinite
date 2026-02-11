package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.command.UserStatusChangeCommand;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;

/**
 * 用户状态变更命令处理器
 * <p>
 * CQRS命令端 - 处理用户状态变更命令
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserStatusChangeCommandHandler {

    private final UserRepository userRepository;

    /**
     * 处理用户状态变更命令
     *
     * @param command 状态变更命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UserStatusChangeCommand command) {
        log.info("Changing status for user ID: {} to status: {}", command.getUserId(), command.getStatus());

        // 1. 查找用户
        UserId userId = new UserId(command.getUserId());
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ServerException(
                    MessageFormat.format(UserDomainException.USER_NOT_FOUND_ERROR.getMsg(),command.getUserId()),
                    UserDomainException.USER_NOT_FOUND_ERROR.getCode()
            ));

        // 2. 变更状态
        UserStatusEnum newStatus = UserStatusEnum.fromCode(command.getStatus());
        user.changeStatus(newStatus);

        // 3. 保存用户
        userRepository.save(user);

        log.info("User status changed successfully for user ID: {} to {}", command.getUserId(), newStatus);
    }
}
