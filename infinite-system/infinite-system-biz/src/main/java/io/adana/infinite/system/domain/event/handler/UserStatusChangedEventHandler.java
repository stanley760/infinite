package io.adana.infinite.system.domain.event.handler;

import io.adana.infinite.system.domain.event.UserStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 用户状态变更事件处理器
 * <p>
 * 负责处理用户状态变更后的相关业务逻辑：
 * 1. 发送状态变更通知
 * 2. 更新缓存
 * 3. 记录审计日志
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserStatusChangedEventHandler {

    // private final NotificationService notificationService;
    // private final UserCacheService userCacheService;
    // private final AuditLogService auditLogService;

    /**
     * 处理用户状态变更事件
     */
    @Async
    @EventListener
    public void handle(UserStatusChangedEvent event) {
        log.info("Handling UserStatusChangedEvent: userId={}, oldStatus={}, newStatus={}",
            event.getUserId(), event.getOldStatus(), event.getNewStatus());

        try {
            // 1. 清除用户缓存
            clearUserCache(event);

            // 2. 发送状态变更通知
            sendStatusChangeNotification(event);

            // 3. 记录审计日志
            recordAuditLog(event);

            log.info("UserStatusChangedEvent handled successfully for userId={}", event.getUserId());

        } catch (Exception e) {
            log.error("Failed to handle UserStatusChangedEvent for userId={}", event.getUserId(), e);
        }
    }

    /**
     * 清除用户缓存
     */
    private void clearUserCache(UserStatusChangedEvent event) {
        log.info("Clearing cache for user: {}", event.getUserId());
        // userCacheService.evict(event.getUserId());
    }

    /**
     * 发送状态变更通知
     */
    private void sendStatusChangeNotification(UserStatusChangedEvent event) {
        log.info("Sending status change notification: userId={}, newStatus={}",
            event.getUserId(), event.getNewStatus());
        // notificationService.sendStatusChangeNotification(event);
    }

    /**
     * 记录审计日志
     */
    private void recordAuditLog(UserStatusChangedEvent event) {
        log.info("Recording audit log for status change: userId={}, {} -> {}",
            event.getUserId(), event.getOldStatus(), event.getNewStatus());
        // auditLogService.record(event);
    }
}
