package io.adana.infinite.system.infrastructure.messaging;

import io.adana.infinite.framework.msg.kafka.core.KafkaOperations;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendMode;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendRequest;
import io.adana.infinite.system.domain.event.*;
import io.adana.infinite.system.infrastructure.messaging.kafka.PasswordChangedKafkaMessage;
import io.adana.infinite.system.infrastructure.messaging.kafka.UserCreatedKafkaMessage;
import io.adana.infinite.system.infrastructure.messaging.kafka.UserRoleAssignedKafkaMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 领域事件 Kafka 桥接发布器
 *
 * <p>按字节模式：关键场景通过 Kafka 广播到下游微服务，非关键场景仅记录日志。
 *
 * <p>事件流：
 *
 * <pre>
 * 聚合根.addDomainEvent(event)
 *   → UserRepositoryImpl.save() → publishDomainEvents()
 *   → Spring 事件总线
 *     → UserDomainEventHandler（进程内副作用：缓存、Token、审计）
 *     → 本类（Kafka 跨服务广播）
 * </pre>
 *
 * <p>职责边界：
 *
 * <ul>
 *   <li>本类负责：将领域事件转换为 Kafka Message 并广播到下游服务
 *   <li>UserDomainEventHandler 负责：进程内副作用
 * </ul>
 *
 * <p>为什么在 infrastructure 层而非 domain 层？
 *
 * <ul>
 *   <li>本类依赖 KafkaOperations（infrastructure 层），按 DDD 依赖规则只能放在 infrastructure 层
 *   <li>聚合根只声明"发生了什么"（addDomainEvent），不知道 Kafka 的存在
 *   <li>依赖方向：infrastructure → domain，不能反转
 * </ul>
 *
 * <p>Kafka 投递策略：
 *
 * <ul>
 *   <li>关键场景（用户创建、角色分配、密码变更）→ Kafka ASYNC 异步发送，不阻塞主流程
 *   <li>非关键场景（用户更新、删除、状态变更、登录）→ 仅日志，不走 Kafka
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DomainEventKafkaPublisher {

    private final KafkaOperations kafkaOperations;

    // ==================== 关键场景：Kafka 广播 ====================

    /**
     * 用户创建 → Kafka 广播
     *
     * <p>下游消费场景：审计系统记录、通知服务发送欢迎邮件、搜索服务索引更新
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserCreated(UserCreatedEvent event) {
        log.info("[Kafka] Publishing UserCreatedEvent: userId={}", event.getUserId());

        publishToKafka("user.created", UserCreatedKafkaMessage.from(event));
    }

    /**
     * 角色分配 → Kafka 广播
     *
     * <p>下游消费场景：网关刷新权限配置、审计系统记录角色分配操作
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRoleAssigned(UserRoleAssignedEvent event) {
        log.info(
                "[Kafka] Publishing UserRoleAssignedEvent: userId={}, roleId={}",
                event.getUserId(),
                event.getRoleId());

        publishToKafka("user.role.assigned", UserRoleAssignedKafkaMessage.from(event));
    }

    /**
     * 密码变更 → Kafka 广播
     *
     * <p>下游消费场景：在线终端强制重新登录、安全审计系统记录
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordChanged(PasswordChangedEvent event) {
        log.info("[Kafka] Publishing PasswordChangedEvent: userId={}", event.getUserId());

        publishToKafka("user.password.changed", PasswordChangedKafkaMessage.from(event));
    }

    // ==================== 非关键场景：仅日志 ====================

    /**
     * 用户更新 → 仅日志
     *
     * <p>非关键场景，进程内 Handler 已处理缓存清除和审计日志，无需 Kafka 广播。 如需广播，添加 publishToKafka() 调用并创建对应 Message 类即可。
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserUpdated(UserUpdatedEvent event) {
        log.info("[Kafka] UserUpdatedEvent (log-only): userId={}", event.getUserId());
    }

    /** 用户删除 → 仅日志 */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserDeleted(UserDeletedEvent event) {
        log.info("[Kafka] UserDeletedEvent (log-only): userId={}", event.getUserId());
    }

    /** 用户状态变更 → 仅日志 */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserStatusChanged(UserStatusChangedEvent event) {
        log.info("[Kafka] UserStatusChangedEvent (log-only): userId={}", event.getUserId());
    }

    /** 用户登录 → 仅日志 */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserLoggedIn(UserLoggedInEvent event) {
        log.info("[Kafka] UserLoggedInEvent (log-only): userId={}", event.getUserId());
    }

    // ==================== 工具方法 ====================

    /**
     * 发送消息到 Kafka
     *
     * <p>使用 ASYNC 模式，不阻塞当前线程。发送失败仅记录错误日志， 不影响主业务流程。如果需要更强的一致性保证，可改用 TRANSACTIONAL 模式。
     *
     * @param topic Kafka topic
     * @param message 消息体（必须继承 BaseMessage）
     */
    private void publishToKafka(String topic, Object message) {
        try {
            KafkaSendRequest request =
                    KafkaSendRequest.builder()
                            .topic(topic)
                            .mode(KafkaSendMode.ASYNC)
                            .payload(message)
                            .build();

            kafkaOperations.send(request);
            log.debug("[Kafka] Message sent to topic={}", topic);
        } catch (Exception e) {
            log.error("[Kafka] Failed to publish event to topic={}", topic, e);
            // 发送失败不影响主业务，可根据需求扩展：
            // 1. 重试机制（配合 Spring Retry）
            // 2. 死信队列（DLQ）
            // 3. Outbox Pattern（事件落库 + CDC 投递）
        }
    }
}
