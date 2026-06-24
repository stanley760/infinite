package io.adana.infinite.framework.msg.rocketmq.core;

import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.adana.infinite.framework.msg.common.BaseMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/**
 * @author stanley
 */
@Slf4j
public class DefaultRocketMQOperations implements RocketMQOperations {

    private final RocketMQTemplate rocketmqTemplate;
    private final RocketMQDestinationResolver destinationResolver;

    public DefaultRocketMQOperations(
            RocketMQTemplate rocketmqTemplate, RocketMQDestinationResolver destinationResolver) {
        this.rocketmqTemplate = rocketmqTemplate;
        this.destinationResolver = destinationResolver;
    }

    @Override
    public Object send(RocketMQSendRequest request) {
        validate(request);
        String destination = destinationResolver.destination(request.getTopic(), request.getTag());
        Message<?> message =
                buildMessage(request.getPayload(), request.getKey(), request.getUserProperties());
        long timeout = request.getTimeout().toMillis();

        return switch (request.getMode()) {
            case SYNC -> rocketmqTemplate.syncSend(destination, message, timeout);
            case ASYNC -> {
                rocketmqTemplate.asyncSend(destination, message, callback(request), timeout);
                yield null;
            }
            case ONEWAY -> {
                rocketmqTemplate.sendOneWay(destination, message);
                yield null;
            }
            case ORDERLY ->
                    rocketmqTemplate.syncSendOrderly(
                            destination,
                            message,
                            required(request.getShardingKey(), "shardingKey"),
                            timeout);
            case ORDERLY_ASYNC -> {
                rocketmqTemplate.asyncSendOrderly(
                        destination,
                        message,
                        required(request.getShardingKey(), "shardingKey"),
                        callback(request),
                        timeout);
                yield null;
            }
            case DELAY ->
                    rocketmqTemplate.syncSend(
                            destination,
                            message,
                            timeout,
                            validDelayLevel(request.getDelayLevel()));
            case BATCH -> sendBatch(destination, request);
            case TRANSACTION ->
                    rocketmqTemplate.sendMessageInTransaction(
                            destination, message, request.getTransactionArg());
        };
    }

    private SendResult sendBatch(String destination, RocketMQSendRequest request) {
        List<?> payloads = request.getPayloads();
        if (CollectionUtils.isEmpty(payloads)) {
            throw new IllegalArgumentException("batch payloads must not be empty");
        }

        List<? extends Message<?>> messages =
                payloads.stream()
                        .map(
                                payload ->
                                        buildMessage(
                                                payload,
                                                request.getKey(),
                                                request.getUserProperties()))
                        .toList();

        int batchSize = request.getBatchSize();
        if (batchSize <= 0 || messages.size() <= batchSize) {
            return rocketmqTemplate.syncSend(
                    destination, messages, request.getTimeout().toMillis());
        }

        SendResult last = null;
        for (List<? extends Message<?>> batch : split(messages, batchSize)) {
            last = rocketmqTemplate.syncSend(destination, batch, request.getTimeout().toMillis());
        }
        return last;
    }

    private Message<?> buildMessage(
            Object payload, String key, Map<String, String> userProperties) {
        if (payload == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
        MessageBuilder<Object> builder = MessageBuilder.withPayload(payload);
        String resolvedKey = resolveKey(payload, key);
        if (StringUtils.hasText(resolvedKey)) {
            builder.setHeader(RocketMQHeaders.KEYS, resolvedKey);
        }
        String traceId = null;

        if (payload instanceof BaseMessage msg) {
            traceId = msg.getTraceId();
        }

        if (!StringUtils.hasText(traceId)) {
            traceId = TraceUtils.getTraceId();
        }

        builder.setHeader(TraceConstants.TRACE_ID, traceId);

        // 添加用户自定义属性
        if (userProperties != null) {
            userProperties.forEach(builder::setHeader);
        }

        return builder.build();
    }

    private String resolveKey(Object payload, String key) {
        if (StringUtils.hasText(key)) {
            return key;
        }
        if (payload instanceof BaseMessage msg) {
            return msg.getKey();
        }
        return null;
    }

    private void validate(RocketMQSendRequest request) {
        required(request.getTopic(), "topic");
        if (request.getMode() == SendMode.BATCH) {
            if (CollectionUtils.isEmpty(request.getPayloads())) {
                throw new IllegalArgumentException("batch payloads must not be empty");
            }
            return;
        }
        if (request.getPayload() == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
    }

    private int validDelayLevel(int delayLevel) {
        if (delayLevel < 1 || delayLevel > 18) {
            throw new IllegalArgumentException("delayLevel must be between 1 and 18");
        }
        return delayLevel;
    }

    private String required(String value, String name) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    private SendCallback callback(RocketMQSendRequest request) {
        if (request.getCallback() != null) {
            return request.getCallback();
        }
        return new SendCallback() {
            @Override
            public void onSuccess(SendResult sendResult) {
                log.debug("RocketMQ async send success: {}", sendResult);
            }

            @Override
            public void onException(Throwable e) {
                log.error("RocketMQ async send failed", e);
            }
        };
    }

    private <T> List<List<T>> split(List<T> source, int size) {
        List<List<T>> result = new ArrayList<>();
        for (int i = 0; i < source.size(); i += size) {
            result.add(source.subList(i, Math.min(i + size, source.size())));
        }
        return result;
    }
}
