package io.adana.infinite.system.domain.event;

import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户创建事件
 *
 * <p>当用户创建成功后发布此事件。 用途：初始化用户权限、发送欢迎邮件、记录审计日志、Kafka 广播到下游服务。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserCreatedEvent extends BaseDomainEvent {

    public UserCreatedEvent() {
        super();
    }

    public UserCreatedEvent(Long userId, String username, LocalDateTime occurredOn) {
        super(userId, username);
        setOccurredOn(occurredOn);
    }
}
