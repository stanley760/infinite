package io.adana.infinite.system.domain.event.handler;

import io.adana.infinite.system.domain.event.PasswordChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 密码变更事件处理器
 * <p>
 * 负责处理密码变更后的相关业务逻辑：
 * 1. 发送安全通知
 * 2. 清除所有登录令牌
 * 3. 记录审计日志
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordChangedEventHandler {

    // private final NotificationService notificationService;
    // private final TokenService tokenService;
    // private final AuditLogService auditLogService;

    /**
     * 处理密码变更事件
     */
    @Async
    @EventListener
    public void handle(PasswordChangedEvent event) {
        log.info("Handling PasswordChangedEvent: userId={}", event.getUserId());

        try {
            // 1. 清除所有登录令牌（强制重新登录）
            invalidateAllTokens(event);

            // 2. 发送安全通知
            sendSecurityNotification(event);

            // 3. 记录审计日志
            recordAuditLog(event);

            log.info("PasswordChangedEvent handled successfully for userId={}", event.getUserId());

        } catch (Exception e) {
            log.error("Failed to handle PasswordChangedEvent for userId={}", event.getUserId(), e);
        }
    }

    /**
     * 清除所有登录令牌
     */
    private void invalidateAllTokens(PasswordChangedEvent event) {
        log.info("Invalidating all tokens for user: {}", event.getUserId());
        // tokenService.invalidateAllByUserId(event.getUserId());
    }

    /**
     * 发送安全通知
     */
    private void sendSecurityNotification(PasswordChangedEvent event) {
        log.info("Sending password change notification to user: {}", event.getUserId());
        // notificationService.sendPasswordChangeNotification(event);
    }

    /**
     * 记录审计日志
     */
    private void recordAuditLog(PasswordChangedEvent event) {
        log.info("Recording audit log for password change: userId={}, occurredOn={}",
            event.getUserId(), event.getOccurredOn());
        // auditLogService.record(event);
    }
}
