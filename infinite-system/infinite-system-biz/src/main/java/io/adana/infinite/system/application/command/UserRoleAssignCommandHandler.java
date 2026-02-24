package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.command.UserRoleAssignCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;

/**
 * 用户角色分配命令处理器
 * <p>
 * CQRS命令端 - 处理用户角色分配命令
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserRoleAssignCommandHandler {

    private final UserRepository userRepository;

    /**
     * 处理用户角色分配命令
     *
     * @param command 角色分配命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UserRoleAssignCommand command) {
        log.info("Assigning roles to user ID: {}, roleIds: {}", command.getUserId(), command.getRoleIds());

        // 1. 查找用户
        UserId userId = new UserId(command.getUserId());
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ServerException(
                    MessageFormat.format(UserDomainException.USER_NOT_FOUND_ERROR.getMsg(),command.getUserId()),
                    UserDomainException.USER_NOT_FOUND_ERROR.getCode()
            ));

        // 2. 清除旧角色并分配新角色
        user.clearRoles();
        user.assignRoles(command.getRoleIds());

        // 3. 保存用户
        userRepository.save(user);

        log.info("Roles assigned successfully for user ID: {}", command.getUserId());
    }
}
