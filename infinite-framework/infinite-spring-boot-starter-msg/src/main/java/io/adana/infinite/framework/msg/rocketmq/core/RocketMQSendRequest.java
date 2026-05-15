package io.adana.infinite.framework.msg.rocketmq.core;

import lombok.Builder;
import lombok.Getter;
import org.apache.rocketmq.client.producer.SendCallback;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Getter
@Builder
public class RocketMQSendRequest {

    private final SendMode mode;
    private final String topic;
    private final String tag;
    private final String key;
    private final Object payload;
    private final List<?> payloads;
    private final String shardingKey;
    private final int delayLevel;
    private final Duration timeout;
    private final int batchSize;
    private final SendCallback callback;
    private final Object transactionArg;
    private final Map<String, String> userProperties;

    public SendMode getMode() {
        return mode == null ? SendMode.SYNC : mode;
    }

    public Duration getTimeout() {
        return timeout == null ? Duration.ofSeconds(3) : timeout;
    }

    public List<?> getPayloads() {
        return payloads == null ? Collections.emptyList() : payloads;
    }

    public Map<String, String> getUserProperties() {
        return userProperties == null ? Collections.emptyMap() : userProperties;
    }
}
