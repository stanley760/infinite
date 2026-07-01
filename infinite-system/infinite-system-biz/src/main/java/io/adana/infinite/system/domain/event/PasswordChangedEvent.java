package io.adana.infinite.system.domain.event;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 密码变更事件
 *
 * <p>当用户密码变更后发布此事件 用途：发送安全通知、清除登录令牌等
 *
 * @author stanley
 */
@Data
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class PasswordChangedEvent extends BaseDomainEvent {

    public PasswordChangedEvent(Long userId, String username, LocalDateTime occurredOn) {
        super(userId, username);
        setOccurredOn(occurredOn);
    }
}
