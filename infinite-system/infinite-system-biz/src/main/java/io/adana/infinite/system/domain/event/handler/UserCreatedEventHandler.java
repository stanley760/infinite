package io.adana.infinite.system.domain.event.handler;

import io.adana.infinite.system.domain.event.UserCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 用户创建事件处理器
 * <p>
 * 负责处理用户创建后的相关业务逻辑：
 * 1. 初始化用户权限
 * 2. 发送欢迎邮件
 * 3. 记录审计日志
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserCreatedEventHandler {

    // 可以注入需要的服务
    // private final EmailService emailService;
    // private final AuditLogService auditLogService;

    /**
     * 处理用户创建事件
     * <p>
     * 使用 @Async 异步处理，不阻塞主流程
     * </p>
     */
    @Async
    @EventListener
    public void handle(UserCreatedEvent event) {
        log.info("Handling UserCreatedEvent: userId={}, username={}",
            event.getUserId(), event.getUsername());

        try {
            // 1. 发送欢迎邮件
            sendWelcomeEmail(event);

            // 2. 初始化用户默认配置
            initUserConfig(event);

            // 3. 记录审计日志
            recordAuditLog(event);

            log.info("UserCreatedEvent handled successfully for userId={}", event.getUserId());

        } catch (Exception e) {
            log.error("Failed to handle UserCreatedEvent for userId={}", event.getUserId(), e);
            // 可以考虑重试或发送到死信队列
        }
    }

    /**
     * 发送欢迎邮件
     */
    private void sendWelcomeEmail(UserCreatedEvent event) {
        log.info("Sending welcome email to user: {}", event.getUsername());
        // emailService.sendWelcomeEmail(event.getUsername());
    }

    /**
     * 初始化用户默认配置
     */
    private void initUserConfig(UserCreatedEvent event) {
        log.info("Initializing default config for user: {}", event.getUserId());
        // 初始化用户默认设置
    }

    /**
     * 记录审计日志
     */
    private void recordAuditLog(UserCreatedEvent event) {
        log.info("Recording audit log for user creation: userId={}, occurredOn={}",
            event.getUserId(), event.getOccurredOn());
        // auditLogService.record(event);
    }
}
