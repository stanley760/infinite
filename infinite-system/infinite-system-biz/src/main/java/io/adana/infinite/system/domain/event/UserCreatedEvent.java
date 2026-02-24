package io.adana.infinite.system.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 用户创建事件
 * <p>
 * 当用户创建成功后发布此事件
 * 用途：初始化用户权限、发送欢迎邮件、记录审计日志等
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserCreatedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 事件唯一标识
     */
    private String eventId = UUID.randomUUID().toString();

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户编号
     */
    private String userNo;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredOn;

    /**
     * 事件版本
     */
    private Integer version = 1;

    public UserCreatedEvent(Long userId, String username, String userNo, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.userNo = userNo;
        this.occurredOn = occurredOn;
    }
}
