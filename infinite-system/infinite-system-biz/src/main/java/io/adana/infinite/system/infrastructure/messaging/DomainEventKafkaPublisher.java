package io.adana.infinite.system.infrastructure.messaging;

import io.adana.infinite.framework.msg.kafka.core.KafkaOperations;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendMode;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendRequest;
import io.adana.infinite.system.domain.event.PasswordChangedEvent;
import io.adana.infinite.system.domain.event.UserCreatedEvent;
import io.adana.infinite.system.domain.event.UserRoleAssignedEvent;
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
 * <p>将领域事件转换为 Kafka Message 并广播到下游服务。 只处理有实际消费者的关键事件。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DomainEventKafkaPublisher {

    private final KafkaOperations kafkaOperations;

    /** 用户创建 → Kafka 广播 */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserCreated(UserCreatedEvent event) {
        log.info("[Kafka] Publishing UserCreatedEvent: userId={}", event.getUserId());
        publishToKafka("user.created", UserCreatedKafkaMessage.from(event));
    }

    /** 角色分配 → Kafka 广播 */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRoleAssigned(UserRoleAssignedEvent event) {
        log.info(
                "[Kafka] Publishing UserRoleAssignedEvent: userId={}, roleId={}",
                event.getUserId(),
                event.getRoleId());
        publishToKafka("user.role.assigned", UserRoleAssignedKafkaMessage.from(event));
    }

    /** 密码变更 → Kafka 广播 */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordChanged(PasswordChangedEvent event) {
        log.info("[Kafka] Publishing PasswordChangedEvent: userId={}", event.getUserId());
        publishToKafka("user.password.changed", PasswordChangedKafkaMessage.from(event));
    }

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
        }
    }
}
