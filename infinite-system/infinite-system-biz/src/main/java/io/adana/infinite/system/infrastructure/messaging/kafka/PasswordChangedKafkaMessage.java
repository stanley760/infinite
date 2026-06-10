package io.adana.infinite.system.infrastructure.messaging.kafka;

import io.adana.infinite.framework.msg.common.BaseMessage;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 密码变更 Kafka 消息
 * <p>
 * 从 {@link io.adana.infinite.system.domain.event.PasswordChangedEvent} 转换而来。
 * <p>
 * 关键场景：密码变更后需要通知所有在线终端强制重新登录，
 * 安全审计系统需要记录密码变更事件。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PasswordChangedKafkaMessage extends BaseMessage {

    private Long userId;
    private String username;
    private LocalDateTime occurredOn;

    /**
     * 从领域事件转换
     */
    public static PasswordChangedKafkaMessage from(io.adana.infinite.system.domain.event.PasswordChangedEvent event) {
        PasswordChangedKafkaMessage msg = new PasswordChangedKafkaMessage();
        msg.setKey(String.valueOf(event.getUserId()));
        msg.setSource("infinite-system");
        msg.setUserId(event.getUserId());
        msg.setUsername(event.getUsername());
        msg.setOccurredOn(event.getOccurredOn());
        return msg;
    }
}
