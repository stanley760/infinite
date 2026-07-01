package io.adana.infinite.system.domain.event;

import io.adana.infinite.system.dto.enums.UserStatusEnum;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户状态变更事件
 *
 * <p>当用户状态变更后发布此事件 用途：发送通知、更新缓存等
 *
 * @author stanley
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserStatusChangedEvent extends BaseDomainEvent {

    /** 变更前状态 */
    private UserStatusEnum oldStatus;

    /** 变更后状态 */
    private UserStatusEnum newStatus;

    public UserStatusChangedEvent(
            Long userId, String username, UserStatusEnum oldStatus, UserStatusEnum newStatus, LocalDateTime occurredOn) {
        super(userId, username);
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        setOccurredOn(occurredOn);
    }
}
