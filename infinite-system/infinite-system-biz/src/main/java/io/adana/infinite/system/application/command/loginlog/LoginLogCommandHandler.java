package io.adana.infinite.system.application.command.loginlog;

import io.adana.infinite.framework.msg.kafka.core.KafkaOperations;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendMode;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendRequest;
import io.adana.infinite.infrabase.api.loginlog.LoginLogMessage;
import io.adana.infinite.infrabase.api.loginlog.LoginLogTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 登录日志命令处理器
 *
 * <p>通过 Kafka 异步发送登录日志消息，不阻塞登录主流程。 消息由 infrabase 的 {@code LoginLogConsumer} 消费并持久化。
 *
 * <p>发送失败仅记录日志，不影响登录流程（登录比日志重要）。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginLogCommandHandler {

    private final KafkaOperations kafkaOperations;

    @Value("${infinite.kafka.topics.login-log:login-log-topic}")
    private String loginLogTopic;

    /**
     * 记录登录日志（异步）
     *
     * @param userId 用户编号（失败时可能为 null）
     * @param userType 用户类型
     * @param username 用户名
     * @param logType 登录方式
     * @param success 是否成功
     * @param failReason 失败原因
     * @param clientIp 客户端 IP
     * @param userAgent User-Agent
     */
    public void recordLoginLog(
            Long userId,
            Integer userType,
            String username,
            LoginLogTypeEnum logType,
            boolean success,
            String failReason,
            String clientIp,
            String userAgent) {
        try {
            LoginLogMessage message =
                    LoginLogMessage.builder()
                            .userId(userId)
                            .userType(userType)
                            .username(username)
                            .logType(logType.getType())
                            .success(success)
                            .failReason(failReason)
                            .clientIp(clientIp)
                            .userAgent(userAgent)
                            .loginTime(java.time.LocalDateTime.now())
                            .build();
            message.setKey(username != null ? username : "unknown");
            message.setSource("system");

            KafkaSendRequest request =
                    KafkaSendRequest.builder()
                            .topic(loginLogTopic)
                            .mode(KafkaSendMode.ONEWAY)
                            .payload(message)
                            .key(message.getKey())
                            .build();

            kafkaOperations.send(request);
            log.debug(
                    "[recordLoginLog] async sent, username={}, logType={}, success={}",
                    username,
                    logType,
                    success);
        } catch (Exception e) {
            // 日志发送失败不阻断登录主流程
            log.warn(
                    "[recordLoginLog] Kafka 发送失败, username={}, logType={}, success={}",
                    username,
                    logType,
                    success,
                    e);
        }
    }
}
