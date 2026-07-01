package io.adana.infinite.system.domain.event;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Data;

/**
 * 领域事件基类
 *
 * <p>提供所有领域事件共享的公共字段：eventId、userId、username、occurredOn、version。
 * 具体事件类继承此类，仅声明自身特有字段。
 *
 * @author stanley
 */
@Data
public abstract class BaseDomainEvent implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    /** 事件唯一标识 */
    private String eventId;

    /** 用户ID */
    private Long userId;

    /** 用户名 */
    private String username;

    /** 事件发生时间 */
    private LocalDateTime occurredOn;

    /** 事件版本号（用于事件演进） */
    private Integer version;

    protected BaseDomainEvent() {
        this.eventId = UUID.randomUUID().toString();
        this.occurredOn = LocalDateTime.now();
        this.version = 1;
    }

    protected BaseDomainEvent(Long userId, String username) {
        this();
        this.userId = userId;
        this.username = username;
    }
}
