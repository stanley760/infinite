package io.adana.infinite.system.domain.event.publisher;

import io.adana.infinite.system.domain.event.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 用户领域事件发布器
 * <p>
 * 负责在事务提交后将领域事件发布到 Spring 事件总线
 * 实际的事件消费由 domain/event/handler 中的处理器完成
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    // ==================== 事件发布（事务提交后） ====================

    /**
     * 发布用户创建事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishUserCreatedEvent(UserCreatedEvent event) {
        log.info("[Event] UserCreated: userId={}, username={}, userNo={}",
            event.getUserId(), event.getUsername(), event.getUserNo());
        // 事件会自动路由到 @EventListener 注解的处理器
        // 如需发送到消息队列，可在此处添加
        // messageQueueService.send("user.created", event);
    }

    /**
     * 发布用户更新事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishUserUpdatedEvent(UserUpdatedEvent event) {
        log.info("[Event] UserUpdated: userId={}", event.getUserId());
    }

    /**
     * 发布用户删除事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishUserDeletedEvent(UserDeletedEvent event) {
        log.info("[Event] UserDeleted: userId={}, deletorId={}",
            event.getUserId(), event.getDeletorId());
    }

    /**
     * 发布用户状态变更事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishUserStatusChangedEvent(UserStatusChangedEvent event) {
        log.info("[Event] UserStatusChanged: userId={}, {} -> {}",
            event.getUserId(), event.getOldStatus(), event.getNewStatus());
    }

    /**
     * 发布用户登录事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishUserLoggedInEvent(UserLoggedInEvent event) {
        log.info("[Event] UserLoggedIn: userId={}, loginIp={}",
            event.getUserId(), event.getLoginIp());
    }

    /**
     * 发布密码变更事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishPasswordChangedEvent(PasswordChangedEvent event) {
        log.info("[Event] PasswordChanged: userId={}", event.getUserId());
    }

    /**
     * 发布用户角色分配事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishUserRoleAssignedEvent(UserRoleAssignedEvent event) {
        log.info("[Event] UserRoleAssigned: userId={}, roleId={}",
            event.getUserId(), event.getRoleId());
    }
}
