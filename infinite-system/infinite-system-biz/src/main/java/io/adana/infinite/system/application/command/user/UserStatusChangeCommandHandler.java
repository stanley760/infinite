package io.adana.infinite.system.application.command.user;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.user.UserRepository;
import io.adana.infinite.system.application.command.UserStatusChangeCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
@Component
@RequiredArgsConstructor
public class UserStatusChangeCommandHandler {

    private final UserRepository userRepository;

    /**
     * 处理用户状态变更命令
     *
     * @param command 状态变更命令
     */
    public void handle(UserStatusChangeCommand command) {
        // 1. 查找用户
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));

        // 2. 根据操作语义调用聚合根的行为方法
        switch (command.getOperation()) {
            case ENABLED -> user.enable();
            case DISABLED -> user.disable();
            case LOCKED -> user.lock();
            case UNLOCK -> user.unlock();
        }

        // 3. 保存用户
        userRepository.save(user);
    }
}
