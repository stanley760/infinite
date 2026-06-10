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
 * 当用户角色分配后发布此事件。
 * 用途：
 * <ul>
 *   <li>清除用户权限缓存，使新角色权限立即生效</li>
 *   <li>记录审计日志（谁给谁分配了什么角色）</li>
 *   <li>通知下游服务（网关权限重载等）</li>
 * </ul>
 * @author stanley
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserRoleAssignedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String eventId = UUID.randomUUID().toString();

    /**
     * 被分配角色的用户ID
     */
    private Long userId;

    /**
     * 被分配角色的用户名
     */
    private String username;

    /**
     * 分配的角色ID
     */
    private Long roleId;

    /**
     * 操作者ID（执行角色分配的管理员）
     */
    private Long operatorId;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredOn;

    /**
     * 事件版本号（用于事件演进）
     */
    private Integer version = 1;

    public UserRoleAssignedEvent(Long userId, String username, Long roleId, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.roleId = roleId;
        this.occurredOn = occurredOn;
    }

    public UserRoleAssignedEvent(Long userId, String username, Long roleId, Long operatorId, LocalDateTime occurredOn) {
        this.userId = userId;
        this.username = username;
        this.roleId = roleId;
        this.operatorId = operatorId;
        this.occurredOn = occurredOn;
    }
}
