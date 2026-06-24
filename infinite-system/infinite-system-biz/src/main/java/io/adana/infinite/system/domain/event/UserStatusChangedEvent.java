package io.adana.infinite.system.domain.event;

import io.adana.infinite.system.dto.enums.UserStatusEnum;
import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户状态变更事件
 *
 * <p>当用户状态变更后发布此事件 用途：发送通知、更新缓存等
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserStatusChangedEvent implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    private String eventId = UUID.randomUUID().toString();
    private Long userId;
    private String username;
    private UserStatusEnum oldStatus;
    private UserStatusEnum newStatus;
    private LocalDateTime occurredOn;
    private Integer version = 1;

    public UserStatusChangedEvent(
            Long userId,
            String username,
            UserStatusEnum oldStatus,
            UserStatusEnum newStatus,
            LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.occurredOn = occurredOn;
    }
}
