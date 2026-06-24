package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.command.UserDeleteCommand;
import java.text.MessageFormat;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户删除命令处理器
 *
 * <p>CQRS命令端 - 处理用户删除命令
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserDeleteCommandHandler {

    private final UserRepository userRepository;

    /**
     * 处理用户删除命令
     *
     * @param command 删除用户命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UserDeleteCommand command) {
        log.info("Deleting user with command: {}", command);

        if (command.getUserIds() != null && !command.getUserIds().isEmpty()) {
            // 批量删除
            handleBatchDelete(command);
        } else {
            // 单个删除
            handleSingleDelete(command);
        }
    }

    /** 处理单个用户删除 */
    private void handleSingleDelete(UserDeleteCommand command) {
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

        // 逻辑删除
        user.delete(command.getOperatorId(), command.getOperatorName());

        userRepository.save(user);

        log.info("User deleted successfully with ID: {}", command.getUserId());
    }

    /** 处理批量用户删除 */
    private void handleBatchDelete(UserDeleteCommand command) {
        for (Long userId : command.getUserIds()) {
            UserId uid = new UserId(userId);
            userRepository
                    .findById(uid)
                    .ifPresent(
                            user -> {
                                user.delete(command.getOperatorId(), command.getOperatorName());
                                userRepository.save(user);
                            });
        }

        log.info("Users batch deleted successfully, count: {}", command.getUserIds().size());
    }
}
