package io.adana.infinite.system.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 用户角色分配事件
 * <p>
 * 当用户角色分配后发布此事件
 * 用途：更新权限缓存等
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserRoleAssignedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String eventId = UUID.randomUUID().toString();
    private Long userId;
    private String username;
    private Long roleId;
    private LocalDateTime occurredOn;
    private Integer version = 1;

    public UserRoleAssignedEvent(Long userId, String username, Long roleId, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.roleId = roleId;
        this.occurredOn = occurredOn;
    }
}
