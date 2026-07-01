package io.adana.infinite.system.domain.event;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户登录事件
 *
 * <p>当用户登录成功后发布此事件 用途：记录登录日志、更新最后登录时间等
 *
 * @author stanley
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserLoggedInEvent extends BaseDomainEvent {

    /** 登录IP */
    private String loginIp;

    public UserLoggedInEvent(Long userId, String username, String loginIp, LocalDateTime occurredOn) {
        super(userId, username);
        this.loginIp = loginIp;
        setOccurredOn(occurredOn);
    }
}
