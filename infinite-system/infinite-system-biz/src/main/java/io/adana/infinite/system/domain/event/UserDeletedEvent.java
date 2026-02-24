package io.adana.infinite.system.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 用户删除事件
 * <p>
 * 当用户删除后发布此事件
 * 用途：清理关联数据、记录审计日志等
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDeletedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String eventId = UUID.randomUUID().toString();
    private Long userId;
    private String username;
    private Long deletorId;
    private LocalDateTime occurredOn;
    private Integer version = 1;

    public UserDeletedEvent(Long userId, String username, Long deletorId, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.deletorId = deletorId;
        this.occurredOn = occurredOn;
    }
}
