package io.adana.infinite.framework.msg.rocketmq.consumer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer;
import lombok.Builder;
import lombok.Getter;

import java.lang.reflect.Method;
import java.util.List;

@Getter
@Builder
public class RocketMQConsumerEndpoint {
    private final Object bean;
    private final String beanName;
    private final String topic;
    private final String tag;
    private final String consumerGroup;
    private final RocketMQConsumer.MessageModel messageModel;
    private final ConsumeMode consumeMode;
    private final int consumeThreadMin;
    private final int consumeThreadMax;
    private final int maxReconsumeTimes;
    private final Class<?> payloadType;
    private final List<HandlerMethod> handlers;

    @Getter
    @Builder
    public static class HandlerMethod {
        private final Method method;
        private final String condition;
        private final boolean throwException;
        private final Class<?> payloadType;
    }
}
