package io.adana.infinite.system.domain.event.handler;

import io.adana.infinite.system.domain.event.UserRoleAssignedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 用户角色分配事件处理器
 * <p>
 * 负责处理用户角色分配后的相关业务逻辑：
 * <ol>
 *   <li>清除用户权限缓存 — 角色变更后权限必须立即失效，避免旧权限残留</li>
 *   <li>记录审计日志 — 记录"谁给谁分配了什么角色"</li>
 *   <li>通知下游服务 — 网关、审计系统等需要感知角色变更</li>
 * </ol>
 * <p>
 * 事件流：
 * todo 需要完善业务逻辑
 * <pre>
 * User.assignRole(roleId)
 *   → addDomainEvent(UserRoleAssignedEvent)
 *   → UserRepositoryImpl.save() → publishDomainEvents()
 *   → Spring 事件总线
 *     → UserRoleAssignedEventHandler.handle() (本处理器，@Async 同步执行)
 *     → UserEventPublisher.onUserRoleAssigned() (事务提交后日志记录)
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserRoleAssignedEventHandler {

    // private final PermissionCacheService permissionCacheService;
    // private final AuditLogService auditLogService;
    // private final NotificationService notificationService;

    /**
     * 处理用户角色分配事件
     * <p>
     * 使用 @Async 异步处理，不阻塞命令端的持久化主流程。
     * 权限缓存清除是关键操作，需要尽快执行。
     *
     * @param event 角色分配事件
     */
    @Async
    @EventListener
    public void handle(UserRoleAssignedEvent event) {
        log.info("Handling UserRoleAssignedEvent: userId={}, roleId={}",
                event.getUserId(), event.getRoleId());

        try {
            // 1. 清除用户权限缓存（最关键：角色变更后权限必须立即失效）
            invalidatePermissionCache(event);

            // 2. 记录审计日志
            recordAuditLog(event);

            // 3. 通知下游服务（网关权限重载等）
            notifyDownstreamServices(event);

            log.info("UserRoleAssignedEvent handled successfully for userId={}, roleId={}",
                    event.getUserId(), event.getRoleId());

        } catch (Exception e) {
            log.error("Failed to handle UserRoleAssignedEvent for userId={}, roleId={}",
                    event.getUserId(), event.getRoleId(), e);
            // 可选：发送到死信队列或重试
        }
    }

    /**
     * 清除用户权限缓存
     * <p>
     * 当用户角色发生变更时，其对应的权限（菜单、API 权限等）缓存必须立即失效。
     * 当前 SecurityFrameworkServiceImpl 使用 Guava LoadingCache，
     * 默认 1 分钟 refreshAfterWrite 被动过期。
     * 角色分配后主动清除缓存，可以将权限不一致窗口从最长 1 分钟缩短到毫秒级。
     */
    private void invalidatePermissionCache(UserRoleAssignedEvent event) {
        log.info("Invalidating permission cache for userId={}", event.getUserId());
        // permissionCacheService.evictByUserId(event.getUserId());
        //
        // 实现示例（接入 SecurityFrameworkServiceImpl 的缓存）：
        // hasAnyRolesCache.invalidate(new KeyValue<>(event.getUserId(), ...));
        // hasAnyPermissionsCache.invalidate(new KeyValue<>(event.getUserId(), ...));
    }

    /**
     * 记录审计日志
     * <p>
     * 记录：操作者、被操作用户、分配的角色、操作时间
     */
    private void recordAuditLog(UserRoleAssignedEvent event) {
        log.info("Recording audit log for role assignment: userId={}, roleId={}, operatorId={}, occurredOn={}",
                event.getUserId(), event.getRoleId(), event.getOperatorId(), event.getOccurredOn());
        // auditLogService.record(AuditLogEntry.builder()
        //     .action("ASSIGN_ROLE")
        //     .operatorId(event.getOperatorId())
        //     .targetUserId(event.getUserId())
        //     .targetRoleId(event.getRoleId())
        //     .occurredOn(event.getOccurredOn())
        //     .build());
    }

    /**
     * 通知下游服务
     * <p>
     * 网关需要感知角色变更以重新加载权限配置。
     * 可通过消息队列发布通知，由网关消费并刷新本地权限缓存。
     */
    private void notifyDownstreamServices(UserRoleAssignedEvent event) {
        log.info("Notifying downstream services for role assignment: userId={}, roleId={}",
                event.getUserId(), event.getRoleId());
        // messageQueueService.send("user.role.assigned", event);
    }
}
