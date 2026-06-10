package io.adana.infinite.system.infrastructure.messaging.kafka;

import io.adana.infinite.framework.msg.common.BaseMessage;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户创建 Kafka 消息
 * <p>
 * 从 {@link io.adana.infinite.system.domain.event.UserCreatedEvent} 转换而来，
 * 继承 {@link BaseMessage} 以获得 traceId 和 source 支持，供 Kafka 传输使用。
 * <p>
 * 领域事件（domain 层）不应依赖 BaseMessage（infrastructure 层），
 * 因此通过此 Message 类做桥接转换。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserCreatedKafkaMessage extends BaseMessage {

    private Long userId;
    private String username;
    private String userNo;
    private LocalDateTime occurredOn;

    /**
     * 从领域事件转换
     */
    public static UserCreatedKafkaMessage from(io.adana.infinite.system.domain.event.UserCreatedEvent event) {
        UserCreatedKafkaMessage msg = new UserCreatedKafkaMessage();
        msg.setKey(String.valueOf(event.getUserId()));
        msg.setSource("infinite-system");
        msg.setUserId(event.getUserId());
        msg.setUsername(event.getUsername());
        msg.setUserNo(event.getUserNo());
        msg.setOccurredOn(event.getOccurredOn());
        return msg;
    }
}
