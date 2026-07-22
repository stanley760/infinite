package io.adana.infinite.system.domain.event;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户角色分配事件
 *
 * <p>当用户角色分配后发布此事件。 用途：
 *
 * <ul>
 *   <li>清除用户权限缓存，使新角色权限立即生效
 *   <li>记录审计日志（谁给谁分配了什么角色）
 *   <li>通知下游服务（网关权限重载等）
 * </ul>
 *
 * @author stanley
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserRoleAssignedEvent extends BaseDomainEvent {

    /** 分配的角色ID */
    private Long roleId;

    /** 操作者ID（执行角色分配的管理员） */
    private Long operatorId;

    public UserRoleAssignedEvent(
            Long userId, String username, Long roleId, LocalDateTime occurredOn) {
        super(userId, username);
        this.roleId = roleId;
        setOccurredOn(occurredOn);
    }

    public UserRoleAssignedEvent(
            Long userId, String username, Long roleId, Long operatorId, LocalDateTime occurredOn) {
        super(userId, username);
        this.roleId = roleId;
        this.operatorId = operatorId;
        setOccurredOn(occurredOn);
    }
}
