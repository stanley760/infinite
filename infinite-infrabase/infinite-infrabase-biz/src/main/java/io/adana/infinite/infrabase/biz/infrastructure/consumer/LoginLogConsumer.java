package io.adana.infinite.infrabase.biz.infrastructure.consumer;

import io.adana.infinite.infrabase.api.loginlog.LoginLogMessage;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.LoginLogMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.LoginLogEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 登录日志 Kafka 消费者
 *
 * <p>消费 system-bib 发送的 {@link LoginLogMessage}，异步持久化到 {@code t_infra_login_log}。
 *
 * <p>消费失败不重试（登录日志非关键数据，丢一条可接受），仅记录告警日志。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginLogConsumer {

    private final LoginLogMapper loginLogMapper;

    @Value("${infinite.kafka.topics.login-log:login-log-topic}")
    private String topic;

    @KafkaListener(
            topics = "${infinite.kafka.topics.login-log:login-log-topic}",
            groupId = "infrabase-login-log")
    public void onMessage(ConsumerRecord<String, Object> record, LoginLogMessage message) {
        try {
            if (message == null) {
                log.warn("[onMessage] 登录日志消息为 null, record={}", record.key());
                return;
            }

            LoginLogEntity entity = new LoginLogEntity();
            entity.setUserId(message.getUserId());
            entity.setUserType(message.getUserType());
            entity.setUsername(message.getUsername());
            entity.setLogType(message.getLogType());
            entity.setSuccess(message.getSuccess());
            entity.setFailReason(message.getFailReason());
            entity.setClientIp(message.getClientIp());
            entity.setUserAgent(message.getUserAgent());
            entity.setLoginTime(message.getLoginTime());

            loginLogMapper.insert(entity);

            log.debug(
                    "[onMessage] 登录日志落库, username={}, success={}, offset={}",
                    message.getUsername(),
                    message.getSuccess(),
                    record.offset());
        } catch (Exception e) {
            log.error("[onMessage] 登录日志落库失败, key={}, offset={}", record.key(), record.offset(), e);
        }
    }
}
