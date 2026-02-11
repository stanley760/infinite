package io.adana.infinite.system.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 用户登录事件
 * <p>
 * 当用户登录成功后发布此事件
 * 用途：记录登录日志、更新最后登录时间等
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserLoggedInEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String eventId = UUID.randomUUID().toString();
    private Long userId;
    private String username;
    private String loginIp;
    private LocalDateTime occurredOn;
    private Integer version = 1;

    public UserLoggedInEvent(Long userId, String username, String loginIp, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.loginIp = loginIp;
        this.occurredOn = occurredOn;
    }
}
