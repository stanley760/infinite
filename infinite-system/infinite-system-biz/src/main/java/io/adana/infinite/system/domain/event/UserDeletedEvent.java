package io.adana.infinite.system.domain.event;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户删除事件
 *
 * <p>当用户删除后发布此事件 用途：清理关联数据、记录审计日志等
 *
 * @author stanley
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserDeletedEvent extends BaseDomainEvent {

    /** 删除者ID */
    private Long deletorId;

    public UserDeletedEvent(Long userId, String username, Long deletorId, LocalDateTime occurredOn) {
        super(userId, username);
        this.deletorId = deletorId;
        setOccurredOn(occurredOn);
    }
}
