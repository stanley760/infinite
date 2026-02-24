package io.adana.infinite.system.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 用户更新事件
 * <p>
 * 当用户信息更新后发布此事件
 * 用途：更新缓存、记录审计日志等
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdatedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String eventId = UUID.randomUUID().toString();
    private Long userId;
    private String username;
    private LocalDateTime occurredOn;
    private Integer version = 1;

    public UserUpdatedEvent(Long userId, String username, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.occurredOn = occurredOn;
    }
}
