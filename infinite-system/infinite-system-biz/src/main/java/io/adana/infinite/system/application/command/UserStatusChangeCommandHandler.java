package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.command.UserStatusChangeCommand;
import java.text.MessageFormat;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户状态变更命令处理器
 *
 * <p>CQRS命令端 - 根据操作语义调用聚合根的行为方法，确保业务约束不被绕过。
 *
 * <p>操作与聚合根方法映射：
 *
 * <ul>
 *   <li>ENABLE → user.enable() — 幂等，已是 ENABLED 则跳过
 *   <li>DISABLE → user.disable() — 幂等，已是 DISABLED 则跳过
 *   <li>LOCK → user.lock() — 幂等，已是 LOCKED 则跳过
 *   <li>UNLOCK → user.unlock() — 前置校验：只有 LOCKED 状态才能解锁
 * </ul>
 *
 * @author stanley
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
        log.info(
                "Changing status for user ID: {} with operation: {}",
                command.getUserId(),
                command.getOperation());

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

        // 2. 根据操作语义调用聚合根的行为方法
        switch (command.getOperation()) {
            case ENABLED -> user.enable();
            case DISABLED -> user.disable();
            case LOCKED -> user.lock();
            case UNLOCK -> user.unlock();
        }

        // 3. 保存用户
        userRepository.save(user);

        log.info(
                "User status changed successfully for user ID: {} with operation: {}",
                command.getUserId(),
                command.getOperation());
    }
}
