package io.adana.infinite.framework.msg.kafka.consumer;

import lombok.Builder;
import lombok.Getter;

import java.lang.reflect.Method;
import java.util.List;

@Getter
@Builder
public class KafkaConsumerEndpoint {

    private final Object bean;
    private final String beanName;
    private final String[] topics;
    private final String consumerGroup;
    private final int concurrency;
    private final boolean autoStartup;
    private final boolean ackOnNoMatchedHandler;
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
