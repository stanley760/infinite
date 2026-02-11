package io.adana.infinite.system.domain.event.handler;

import io.adana.infinite.system.domain.event.UserLoggedInEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 用户登录事件处理器
 * <p>
 * 负责处理用户登录后的相关业务逻辑：
 * 1. 记录登录日志
 * 2. 更新在线用户列表
 * 3. 检测异常登录
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserLoggedInEventHandler {

    // private final LoginLogService loginLogService;
    // private final OnlineUserService onlineUserService;

    /**
     * 处理用户登录事件
     */
    @Async
    @EventListener
    public void handle(UserLoggedInEvent event) {
        log.info("Handling UserLoggedInEvent: userId={}, loginIp={}",
            event.getUserId(), event.getLoginIp());

        try {
            // 1. 记录登录日志
            recordLoginLog(event);

            // 2. 更新在线用户列表
            updateOnlineUsers(event);

            // 3. 检测异常登录（可选）
            detectAbnormalLogin(event);

            log.info("UserLoggedInEvent handled successfully for userId={}", event.getUserId());

        } catch (Exception e) {
            log.error("Failed to handle UserLoggedInEvent for userId={}", event.getUserId(), e);
        }
    }

    /**
     * 记录登录日志
     */
    private void recordLoginLog(UserLoggedInEvent event) {
        log.info("Recording login log: userId={}, loginIp={}, occurredOn={}",
            event.getUserId(), event.getLoginIp(), event.getOccurredOn());
        // loginLogService.record(event);
    }

    /**
     * 更新在线用户列表
     */
    private void updateOnlineUsers(UserLoggedInEvent event) {
        log.info("Updating online users list: userId={}", event.getUserId());
        // onlineUserService.add(event.getUserId());
    }

    /**
     * 检测异常登录
     */
    private void detectAbnormalLogin(UserLoggedInEvent event) {
        // 检测异地登录、频繁登录等异常情况
        log.info("Detecting abnormal login for user: {}", event.getUserId());
    }
}
