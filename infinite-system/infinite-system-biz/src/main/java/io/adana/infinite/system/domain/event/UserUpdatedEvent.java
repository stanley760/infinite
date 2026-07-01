package io.adana.infinite.system.domain.event;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户更新事件
 *
 * <p>当用户信息更新后发布此事件 用途：更新缓存、记录审计日志等
 *
 * @author stanley
 */
@Data
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserUpdatedEvent extends BaseDomainEvent {

    public UserUpdatedEvent(Long userId, String username, LocalDateTime occurredOn) {
        super(userId, username);
        setOccurredOn(occurredOn);
    }
}
