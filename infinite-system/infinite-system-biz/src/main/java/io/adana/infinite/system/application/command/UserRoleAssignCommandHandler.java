package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.command.UserRoleAssignCommand;
import java.text.MessageFormat;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
 * 角色分配涉及关联表 t_user_role。 聚合根内部维护 Set&lt;UserRole&gt; 状态，仓储在 save() 中统一负责关联表的同步（先删后插）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserRoleAssignCommandHandler {

    private final UserRepository userRepository;

    /**
     * 处理用户角色分配命令
     *
     * <p>流程： 1. 从仓储重建聚合根 2. 调用聚合根业务方法变更状态（内存） 3. 持久化聚合根（仓储统一负责 t_user 主表和 t_user_role 关联表的同步） 4.
     * 领域事件在持久化成功后由 UserRepositoryImpl.publishDomainEvents() 发布
     *
     * @param command 角色分配命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UserRoleAssignCommand command) {
        log.info(
                "Assigning roles to user ID: {}, roleIds: {}",
                command.getUserId(),
                command.getRoleIds());

        // 1. 从仓储重建聚合根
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

        // 2. 调用聚合根业务方法变更状态
        //    clearRoles() + assignRoles() 在内存中更新 Set<UserRole>
        //    assignRoles() 内部为每个角色发布 UserRoleAssignedEvent（含 operatorId）
        user.clearRoles();
        user.assignRoles(command.getRoleIds(), command.getOperatorId());

        // 3. 持久化聚合根
        //    UserRepositoryImpl.save() 统一负责：
        //    a. t_user 主表的 update
        //    b. t_user_role 关联表的同步（先删后插）
        //    c. 领域事件的提取与发布
        userRepository.save(user);

        log.info("Roles assigned successfully for user ID: {}", command.getUserId());
    }
}
