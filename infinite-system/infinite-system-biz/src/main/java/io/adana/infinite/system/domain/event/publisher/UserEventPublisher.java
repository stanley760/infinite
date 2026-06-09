package io.adana.infinite.system.domain.event.publisher;

import io.adana.infinite.system.domain.event.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 用户领域事件日志记录与扩展桥接
 * <p>
 * 事件流：
 * <pre>
 * 聚合根.addDomainEvent(event)
 *   → UserRepositoryImpl.save() 提取事件并调用 applicationEventPublisher.publishEvent()
 *   → Spring 事件总线分发
 *     → @EventListener (同步处理，如 UserRoleAssignedEventHandler)
 *     → @TransactionalEventListener(AFTER_COMMIT) (事务提交后处理，如本类)
 * </pre>
 * <p>
 * 本类的职责：
 * <ul>
 *   <li>事务提交后记录事件日志（审计追踪）</li>
 *   <li>未来可扩展：将事件转发到消息队列（Kafka/RocketMQ）供跨微服务消费</li>
 * </ul>
 * <p>
 * 注意：本类 NOT 负责事件的"发布"——发布由 UserRepositoryImpl 中的
 * publishDomainEvents() 完成。本类只是 Spring 事件总线的一个消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    // ==================== 事件日志记录（事务提交后） ====================

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserCreated(UserCreatedEvent event) {
        log.info("[Event] UserCreated: userId={}, username={}, userNo={}",
            event.getUserId(), event.getUsername(), event.getUserNo());
        // 扩展点：messageQueueService.send("user.created", event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserUpdated(UserUpdatedEvent event) {
        log.info("[Event] UserUpdated: userId={}", event.getUserId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserDeleted(UserDeletedEvent event) {
        log.info("[Event] UserDeleted: userId={}, deletorId={}",
            event.getUserId(), event.getDeletorId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserStatusChanged(UserStatusChangedEvent event) {
        log.info("[Event] UserStatusChanged: userId={}, {} -> {}",
            event.getUserId(), event.getOldStatus(), event.getNewStatus());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserLoggedIn(UserLoggedInEvent event) {
        log.info("[Event] UserLoggedIn: userId={}, loginIp={}",
            event.getUserId(), event.getLoginIp());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordChanged(PasswordChangedEvent event) {
        log.info("[Event] PasswordChanged: userId={}", event.getUserId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRoleAssigned(UserRoleAssignedEvent event) {
        log.info("[Event] UserRoleAssigned: userId={}, roleId={}",
            event.getUserId(), event.getRoleId());
    }
}