package io.adana.infinite.system.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 密码变更事件
 * <p>
 * 当用户密码变更后发布此事件
 * 用途：发送安全通知、清除登录令牌等
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordChangedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String eventId = UUID.randomUUID().toString();
    private Long userId;
    private String username;
    private LocalDateTime occurredOn;
    private Integer version = 1;

    public PasswordChangedEvent(Long userId, String username, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.occurredOn = occurredOn;
    }
}
