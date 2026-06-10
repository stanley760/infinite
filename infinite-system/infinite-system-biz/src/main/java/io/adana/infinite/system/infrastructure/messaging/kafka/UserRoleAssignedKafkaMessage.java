package io.adana.infinite.system.infrastructure.messaging.kafka;

import io.adana.infinite.framework.msg.common.BaseMessage;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户角色分配 Kafka 消息
 * <p>
 * 从 {@link io.adana.infinite.system.domain.event.UserRoleAssignedEvent} 转换而来。
 * <p>
 * 关键场景：角色变更后网关需要感知以刷新权限配置，
 * 审计系统需要记录"谁给谁分配了什么角色"。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserRoleAssignedKafkaMessage extends BaseMessage {

    private Long userId;
    private String username;
    private Long roleId;
    private Long operatorId;
    private LocalDateTime occurredOn;

    /**
     * 从领域事件转换
     */
    public static UserRoleAssignedKafkaMessage from(io.adana.infinite.system.domain.event.UserRoleAssignedEvent event) {
        UserRoleAssignedKafkaMessage msg = new UserRoleAssignedKafkaMessage();
        msg.setKey(String.valueOf(event.getUserId()));
        msg.setSource("infinite-system");
        msg.setUserId(event.getUserId());
        msg.setUsername(event.getUsername());
        msg.setRoleId(event.getRoleId());
        msg.setOperatorId(event.getOperatorId());
        msg.setOccurredOn(event.getOccurredOn());
        return msg;
    }
}
