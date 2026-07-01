package io.adana.infinite.system.application.command.permission;

import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.user.UserRepository;
import io.adana.infinite.system.application.command.UserRoleAssignCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 用户角色分配命令处理器
 *
 * <p>CQRS命令端 - 处理用户角色分配命令
 *
 * <p>DDD + CQRS 职责划分：
 *
 * <ul>
 *   <li>聚合根 (User)：负责业务规则校验、状态变更、发布领域事件
 *   <li>命令处理器 (本类)：负责编排业务流程、协调仓储持久化
 *   <li>仓储 (Repository)：负责聚合的持久化和重建，包括关联表同步
 * </ul>
 *
 * @author stanley
 */
@Component
@RequiredArgsConstructor
public class UserRoleAssignCommandHandler {

    private final UserRepository userRepository;

    /**
     * 处理用户角色分配命令
     *
     * @param command 角色分配命令
     */
    public void handle(UserRoleAssignCommand command) {
        // 1. 从仓储重建聚合根
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));

        //todo  2. 调用聚合根业务方法变更状态
//        user.clearRoles();
//        user.assignRoles(command.getRoleIds(), command.getOperatorId());

        // 3. 持久化聚合根
        userRepository.save(user);
    }
}
