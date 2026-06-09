package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.dto.command.UserRoleAssignCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;
import java.util.List;

/**
 * 用户角色分配命令处理器
 * <p>
 * CQRS命令端 - 处理用户角色分配命令
 * <p>
 * DDD + CQRS 职责划分：
 * <ul>
 *   <li>聚合根 (User)：负责业务规则校验、状态变更、发布领域事件</li>
 *   <li>命令处理器 (本类)：负责编排业务流程、协调仓储持久化</li>
 *   <li>仓储 (Repository)：负责聚合的持久化和重建</li>
 * </ul>
 * 角色分配涉及两张表：t_user（冗余 role_ids）和 t_user_role（关联表）。
 * 聚合根内部维护 Set&lt;UserRole&gt; 状态，命令处理器负责将聚合内的状态变更同步到两张表。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserRoleAssignCommandHandler {

    private final UserRepository userRepository;

    private final UserRoleRepository userRoleRepository;

    /**
     * 处理用户角色分配命令
     * <p>
     * 流程：
     * 1. 从仓储重建聚合根
     * 2. 调用聚合根业务方法变更状态（内存）
     * 3. 持久化聚合根（t_user 表，含 role_ids 冗余字段）
     * 4. 持久化聚合内实体（t_user_role 关联表）
     * 5. 领域事件在事务提交后由 UserEventPublisher 发布
     *
     * @param command 角色分配命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UserRoleAssignCommand command) {
        log.info("Assigning roles to user ID: {}, roleIds: {}", command.getUserId(), command.getRoleIds());

        // 1. 从仓储重建聚合根
        UserId userId = new UserId(command.getUserId());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ServerException(
                        MessageFormat.format(UserDomainException.USER_NOT_FOUND_ERROR.getMsg(), command.getUserId()),
                        UserDomainException.USER_NOT_FOUND_ERROR.getCode()
                ));

        // 2. 调用聚合根业务方法变更状态
        //    clearRoles() + assignRoles() 在内存中更新 Set<UserRole>
        //    assignRoles() 内部为每个角色发布 UserRoleAssignedEvent（含 operatorId）
        user.clearRoles();
        user.assignRoles(command.getRoleIds(), command.getOperatorId());

        // 3. 持久化聚合根（t_user 表，包含 role_ids 冗余字段）
        userRepository.save(user);

        // 4. 持久化聚合内实体（t_user_role 关联表）
        //    DDD 中聚合内实体的持久化由命令处理器协调，而非聚合根本身。
        //    采用"先删后插"策略保证数据一致性：
        //    a. 删除该用户所有旧的角色关联
        //    b. 批量插入新的角色关联
        userRoleRepository.deleteByUserId(command.getUserId());

        List<UserRole> userRoles = user.getRoles().stream()
                .map(role -> new UserRole(command.getUserId(), role.getRoleId()))
                .toList();
        if (!userRoles.isEmpty()) {
            userRoleRepository.saveBatch(userRoles);
        }

        // 5. 领域事件在事务提交后由 @TransactionalEventListener 自动发布，
        //    无需在此显式调用。

        log.info("Roles assigned successfully for user ID: {}", command.getUserId());
    }
}
