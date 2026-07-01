package io.adana.infinite.system.domain.event;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户创建事件
 *
 * <p>当用户创建成功后发布此事件 用途：初始化用户权限、发送欢迎邮件、记录审计日志等
 *
 * @author stanley
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserCreatedEvent extends BaseDomainEvent {

    /** 用户编号 */
    private String userNo;

    public UserCreatedEvent(Long userId, String username, String userNo, LocalDateTime occurredOn) {
        super(userId, username);
        this.userNo = userNo;
        setOccurredOn(occurredOn);
    }
}
