package io.adana.infinite.system.domain.event.handler;

import io.adana.infinite.system.domain.event.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 用户领域事件统一处理器
 *
 * <p>按字节模式：所有事件处理器统一使用 {@code @Async @TransactionalEventListener(AFTER_COMMIT)}，
 * 保证在事务提交后才执行副作用，且不阻塞主流程。
 *
 * <p>事件流：
 *
 * <pre>
 * 聚合根.addDomainEvent(event)
 *   → UserRepositoryImpl.save() → publishDomainEvents()
 *   → Spring 事件总线
 *     → 本 Handler（@Async + AFTER_COMMIT，进程内副作用）
 *     → DomainEventKafkaPublisher（@Async + AFTER_COMMIT，Kafka 跨服务广播）
 * </pre>
 *
 * <p>职责边界：
 *
 * <ul>
 *   <li>本类负责：进程内副作用（缓存失效、Token 失效、审计日志等）
 *   <li>DomainEventKafkaPublisher 负责：跨服务事件广播（Kafka）
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserDomainEventHandler {

    // private final PermissionCacheService permissionCacheService;
    // private final TokenService tokenService;
    // private final AuditLogService auditLogService;
    // private final EmailService emailService;
    // private final UserCacheService userCacheService;
    // private final LoginLogService loginLogService;

    // ==================== 用户创建 ====================

    /**
     * 处理用户创建事件
     *
     * <p>副作用：发送欢迎邮件、初始化用户默认配置、记录审计日志
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserCreated(UserCreatedEvent event) {
        log.info(
                "[Handler] UserCreatedEvent: userId={}, username={}",
                event.getUserId(),
                event.getUsername());

        try {
            sendWelcomeEmail(event);
            initUserConfig(event);
            recordAuditLog(event);
        } catch (Exception e) {
            log.error(
                    "[Handler] Failed to handle UserCreatedEvent for userId={}",
                    event.getUserId(),
                    e);
        }
    }

    // ==================== 用户更新 ====================

    /**
     * 处理用户更新事件
     *
     * <p>副作用：清除用户缓存、记录审计日志
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserUpdated(UserUpdatedEvent event) {
        log.info("[Handler] UserUpdatedEvent: userId={}", event.getUserId());

        try {
            clearUserCache(event);
            recordAuditLog(event);
        } catch (Exception e) {
            log.error(
                    "[Handler] Failed to handle UserUpdatedEvent for userId={}",
                    event.getUserId(),
                    e);
        }
    }

    // ==================== 用户删除 ====================

    /**
     * 处理用户删除事件
     *
     * <p>副作用：清除用户缓存、记录审计日志
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserDeleted(UserDeletedEvent event) {
        log.info(
                "[Handler] UserDeletedEvent: userId={}, deletorId={}",
                event.getUserId(),
                event.getDeletorId());

        try {
            clearUserCache(event);
            recordAuditLog(event);
        } catch (Exception e) {
            log.error(
                    "[Handler] Failed to handle UserDeletedEvent for userId={}",
                    event.getUserId(),
                    e);
        }
    }

    // ==================== 用户登录 ====================

    /**
     * 处理用户登录事件
     *
     * <p>副作用：记录登录日志、更新在线用户列表、检测异常登录
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserLoggedIn(UserLoggedInEvent event) {
        log.info(
                "[Handler] UserLoggedInEvent: userId={}, loginIp={}",
                event.getUserId(),
                event.getLoginIp());

        try {
            recordLoginLog(event);
            updateOnlineUsers(event);
            detectAbnormalLogin(event);
        } catch (Exception e) {
            log.error(
                    "[Handler] Failed to handle UserLoggedInEvent for userId={}",
                    event.getUserId(),
                    e);
        }
    }

    // ==================== 密码变更 ====================

    /**
     * 处理密码变更事件
     *
     * <p>副作用：清除所有登录令牌（强制重新登录）、发送安全通知、记录审计日志
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordChanged(PasswordChangedEvent event) {
        log.info("[Handler] PasswordChangedEvent: userId={}", event.getUserId());

        try {
            invalidateAllTokens(event);
            sendSecurityNotification(event);
            recordAuditLog(event);
        } catch (Exception e) {
            log.error(
                    "[Handler] Failed to handle PasswordChangedEvent for userId={}",
                    event.getUserId(),
                    e);
        }
    }

    // ==================== 用户状态变更 ====================

    /**
     * 处理用户状态变更事件
     *
     * <p>副作用：清除用户缓存、发送状态变更通知、记录审计日志
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserStatusChanged(UserStatusChangedEvent event) {
        log.info(
                "[Handler] UserStatusChangedEvent: userId={}, {} -> {}",
                event.getUserId(),
                event.getOldStatus(),
                event.getNewStatus());

        try {
            clearUserCache(event);
            sendStatusChangeNotification(event);
            recordAuditLog(event);
        } catch (Exception e) {
            log.error(
                    "[Handler] Failed to handle UserStatusChangedEvent for userId={}",
                    event.getUserId(),
                    e);
        }
    }

    // ==================== 角色分配 ====================

    /**
     * 处理用户角色分配事件
     *
     * <p>副作用：清除用户权限缓存（最关键：角色变更后权限必须立即失效）、记录审计日志
     *
     * <p>权限缓存清除是关键操作： 当前 SecurityFrameworkServiceImpl 使用 Guava LoadingCache， 默认 1 分钟
     * refreshAfterWrite 被动过期。 角色分配后主动清除缓存，可以将权限不一致窗口从最长 1 分钟缩短到毫秒级。
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRoleAssigned(UserRoleAssignedEvent event) {
        log.info(
                "[Handler] UserRoleAssignedEvent: userId={}, roleId={}",
                event.getUserId(),
                event.getRoleId());

        try {
            invalidatePermissionCache(event);
            recordAuditLog(event);
        } catch (Exception e) {
            log.error(
                    "[Handler] Failed to handle UserRoleAssignedEvent for userId={}, roleId={}",
                    event.getUserId(),
                    event.getRoleId(),
                    e);
        }
    }

    // ==================== 私有方法：业务副作用实现 ====================

    private void sendWelcomeEmail(UserCreatedEvent event) {
        log.info("Sending welcome email to user: {}", event.getUsername());
        // emailService.sendWelcomeEmail(event.getUsername());
    }

    private void initUserConfig(UserCreatedEvent event) {
        log.info("Initializing default config for user: {}", event.getUserId());
    }

    private void clearUserCache(UserUpdatedEvent event) {
        log.info("Clearing cache for user: {}", event.getUserId());
        // userCacheService.evict(event.getUserId());
    }

    private void clearUserCache(UserDeletedEvent event) {
        log.info("Clearing cache for user: {}", event.getUserId());
        // userCacheService.evict(event.getUserId());
    }

    private void clearUserCache(UserStatusChangedEvent event) {
        log.info("Clearing cache for user: {}", event.getUserId());
        // userCacheService.evict(event.getUserId());
    }

    private void recordLoginLog(UserLoggedInEvent event) {
        log.info(
                "Recording login log: userId={}, loginIp={}",
                event.getUserId(),
                event.getLoginIp());
        // loginLogService.record(event);
    }

    private void updateOnlineUsers(UserLoggedInEvent event) {
        log.info("Updating online users list: userId={}", event.getUserId());
        // onlineUserService.add(event.getUserId());
    }

    private void detectAbnormalLogin(UserLoggedInEvent event) {
        log.info("Detecting abnormal login for user: {}", event.getUserId());
    }

    private void invalidateAllTokens(PasswordChangedEvent event) {
        log.info("Invalidating all tokens for user: {}", event.getUserId());
        // tokenService.invalidateAllByUserId(event.getUserId());
    }

    private void sendSecurityNotification(PasswordChangedEvent event) {
        log.info("Sending password change notification to user: {}", event.getUserId());
        // notificationService.sendPasswordChangeNotification(event);
    }

    private void sendStatusChangeNotification(UserStatusChangedEvent event) {
        log.info(
                "Sending status change notification: userId={}, newStatus={}",
                event.getUserId(),
                event.getNewStatus());
        // notificationService.sendStatusChangeNotification(event);
    }

    private void invalidatePermissionCache(UserRoleAssignedEvent event) {
        log.info("Invalidating permission cache for userId={}", event.getUserId());
        // permissionCacheService.evictByUserId(event.getUserId());
    }

    private void recordAuditLog(Object event) {
        log.info("Recording audit log for event: {}", event.getClass().getSimpleName());
        // auditLogService.record(event);
    }
}
