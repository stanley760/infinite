package io.adana.infinite.framework.msg.rocketmq.template;

import com.alibaba.fastjson.JSONObject;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.msg.rocketmq.config.RocketMQProperties;
import io.adana.infinite.framework.msg.rocketmq.constant.RocketMQConstant;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import jakarta.annotation.Resource;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/12/05 00:24
 **/
@Slf4j
@Component
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class RocketMQRestTemplate {

    @Getter
    private final RocketMQTemplate rocketMQTemplate;

    @Resource
    private RocketMQProperties rocketMQProperties;

    /**
     * 构建目的地
     */
    public String buildDestination(String topic, String tag) {
        return reBuildTopic(topic) + RocketMQConstant.DELIMITER + tag;
    }

    /**
     * 根据环境重新隔离topic
     *
     * @param topic 原始topic
     */
    private String reBuildTopic(String topic) {
        if (rocketMQProperties.isEnabledIsolation() && StringUtils.hasText(rocketMQProperties.getEnvironment())) {
            return topic + RocketMQConstant.UNDERLINE + rocketMQProperties.getEnvironment();
        }
        return topic;
    }

    /**
     * 发送同步消息
     */
    public <T extends BaseMQMessage> SendResult send(String topic, String tag, T message) {
        // 注意分隔符
        return send(buildDestination(topic, tag), message);
    }

    public <T extends BaseMQMessage> SendResult send(String destination, T message) {
        // 设置业务键，此处根据公共的参数进行处理
        // 更多的其它基础业务处理...
        Message<T> sendMessage = MessageBuilder.withPayload(message).setHeader(RocketMQHeaders.KEYS, message.getKey()).build();
        SendResult sendResult = rocketMQTemplate.syncSend(destination, sendMessage);
        log.info("[{}]同步消息[{}]发送结果[{}]", destination, JacksonUtil.toJsonString(message), JSONObject.toJSON(sendResult));
        return sendResult;
    }

    /**
     * 发送异步消息
     */
    public <T extends BaseMQMessage> void sendAsync(String topic, String tag, T message, SendCallback callback) {
        sendAsync(buildDestination(topic, tag), message, callback);
    }

    public <T extends BaseMQMessage> void sendAsync(String destination, T message, SendCallback callback) {
        Message<T> sendMessage = MessageBuilder.withPayload(message)
                .setHeader(RocketMQHeaders.KEYS, message.getKey())
                .build();
        rocketMQTemplate.asyncSend(destination, sendMessage, callback);
        log.info("[{}]异步消息[{}]发送开始", destination, JSONObject.toJSON(message));
    }

    /**
     * 发送延迟消息
     */
    public <T extends BaseMQMessage> SendResult sendDelay(String topic, String tag, T message, int delayLevel, long timeout) {
        return sendDelay(buildDestination(topic, tag), message, delayLevel, timeout);
    }

    public <T extends BaseMQMessage> SendResult sendDelay(String destination, T message, int delayLevel, long timeout) {
        Message<T> sendMessage = MessageBuilder.withPayload(message).setHeader(RocketMQHeaders.KEYS, message.getKey()).build();
        SendResult sendResult = rocketMQTemplate.syncSend(destination, sendMessage, timeout, delayLevel);
        log.info("[{}]延迟等级[{}]消息[{}]发送结果[{}]", destination, delayLevel, JacksonUtil.toJsonString(message), JacksonUtil.toJsonString(sendResult));
        return sendResult;
    }

    /**
     * 发送单向消息
     */
    public <T extends BaseMQMessage> void sendOneWay(String topic, String tag, T message) {
        sendOneWay(buildDestination(topic, tag), message);
    }

    public <T extends BaseMQMessage> void sendOneWay(String destination, T message) {
        Message<T> sendMessage = MessageBuilder.withPayload(message).setHeader(RocketMQHeaders.KEYS, message.getKey()).build();
        rocketMQTemplate.sendOneWay(destination, sendMessage);
        log.info("[{}]单向消息[{}]发送成功", destination, JacksonUtil.toJsonString(message));
    }

    /**
     * 发送顺序消息
     */
    public <T extends BaseMQMessage> SendResult sendOrderly(String topic, String tag, T message, String shardingKey) {
        String destination = buildDestination(topic, tag);

        Message<T> sendMessage = MessageBuilder.withPayload(message)
                .setHeader(RocketMQHeaders.KEYS, message.getKey())
                .build();

        SendResult sendResult = rocketMQTemplate.syncSendOrderly(destination, sendMessage, shardingKey);
        log.info("[{}]顺序消息[{}]发送结果[{}]", destination, JacksonUtil.toJsonString(message), JacksonUtil.toJsonString(sendResult));
        return sendResult;
    }

    /**
     * 发送异步顺序消息
     */
    public <T extends BaseMQMessage> void sendOrderlyAsync(String topic, String tag, T message, String shardingKey, SendCallback callback) {
        String destination = buildDestination(topic, tag);

        Message<T> sendMessage = MessageBuilder.withPayload(message)
                .setHeader(RocketMQHeaders.KEYS, message.getKey())
                .build();

        rocketMQTemplate.asyncSendOrderly(destination, sendMessage, shardingKey, callback);
        log.info("[{}]异步顺序消息[{}]发送开始", destination, JacksonUtil.toJsonString(message));
    }

    /**
     * 发送事务消息
     */
    public <T extends BaseMQMessage> void sendTransaction(String topic, String tag, T message,
                                                          TransactionSendResultCallback<T> transactionCallback) {
        String destination = buildDestination(topic, tag);

        Message<T> sendMessage = MessageBuilder.withPayload(message)
                .setHeader(RocketMQHeaders.KEYS, message.getKey())
                .build();

        rocketMQTemplate.sendMessageInTransaction(destination, sendMessage, transactionCallback);
        log.info("[{}]事务消息[{}]发送开始", destination, JacksonUtil.toJsonString(message));
    }

    /**
     * 批量发送消息
     */
    public <T extends BaseMQMessage> void sendBatch(String topic, String tag, List<T> messages, SendCallback callback) {
        if (messages == null || messages.isEmpty()) {
            throw new IllegalArgumentException("消息列表不能为空");
        }

        String destination = buildDestination(topic, tag);
        List<Message<?>> messageList = messages.stream()
                .map(message -> MessageBuilder.withPayload(message)
                        .setHeader(RocketMQHeaders.KEYS, message.getKey())
                        .build())
                .collect(Collectors.toList());

        rocketMQTemplate.asyncSend(destination, messageList, callback);
        log.info("[{}]异步批量消息[{}]条发送开始", destination, messages.size());
    }
}
