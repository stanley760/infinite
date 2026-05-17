package io.adana.infinite.framework.msg.rocketmq.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer;
import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;
import io.adana.infinite.framework.msg.rocketmq.consumer.ConsumeMode;
import io.adana.infinite.framework.msg.rocketmq.consumer.MethodRocketMQMessageListener;
import io.adana.infinite.framework.msg.rocketmq.consumer.RocketMQConsumerEndpoint;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQDestinationResolver;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.remoting.protocol.heartbeat.MessageModel;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
public class DefaultRocketMQConsumerRegistry implements RocketMQConsumerRegistry, BeanFactoryAware {

    private final RocketMQDestinationResolver destinationResolver;
    private final Environment environment;
    private final ObjectMapper objectMapper;
    private final List<DefaultMQPushConsumer> consumers = new ArrayList<>();
    private BeanFactory beanFactory;

    public DefaultRocketMQConsumerRegistry(RocketMQDestinationResolver destinationResolver,
                                           Environment environment,
                                           ObjectProvider<ObjectMapper> objectMapperProvider) {
        this.destinationResolver = destinationResolver;
        this.environment = environment;
        this.objectMapper = objectMapperProvider.getIfAvailable(DefaultRocketMQConsumerRegistry::defaultObjectMapper);
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    @Override
    public void registerConsumer(Object consumerBean, String beanName) {
        Class<?> targetClass = AopProxyUtils.ultimateTargetClass(consumerBean);
        RocketMQConsumer annotation = AnnotationUtils.findAnnotation(targetClass, RocketMQConsumer.class);
        if (annotation == null) {
            throw new IllegalStateException("@RocketMQConsumer annotation not found: " + beanName);
        }
        RocketMQConsumerEndpoint endpoint = buildEndpoint(consumerBean, beanName, targetClass, annotation);
        try {
            DefaultMQPushConsumer consumer = createConsumer(endpoint);
            consumers.add(consumer);
            log.info("RocketMQ consumer started, bean={}, topic={}, group={}",
                    beanName, endpoint.getTopic(), endpoint.getConsumerGroup());
        } catch (Exception e) {
            throw new IllegalStateException("start RocketMQ consumer failed: " + beanName, e);
        }
    }

    private RocketMQConsumerEndpoint buildEndpoint(Object bean, String beanName, Class<?> targetClass, RocketMQConsumer annotation) {
        List<RocketMQConsumerEndpoint.HandlerMethod> handlers = findHandlers(targetClass);
        if (handlers.isEmpty()) {
            throw new IllegalStateException("@RocketMQConsumer bean must declare at least one @RocketMQMessageHandler method: " + beanName);
        }
        Class<?> payloadType = handlers.stream()
                .map(RocketMQConsumerEndpoint.HandlerMethod::getPayloadType)
                .min(Comparator.comparing(Class::getName))
                .orElseThrow();

        return RocketMQConsumerEndpoint.builder()
                .bean(bean)
                .beanName(beanName)
                .topic(destinationResolver.topic(annotation.topic()))
                .tag(annotation.tag())
                .consumerGroup(destinationResolver.consumerGroup(annotation.consumerGroup()))
                .messageModel(annotation.messageModel())
                .consumeMode(annotation.orderly() ? ConsumeMode.ORDERLY : ConsumeMode.CONCURRENTLY)
                .consumeThreadMin(annotation.consumeThreadMin())
                .consumeThreadMax(annotation.consumeThreadMax())
                .maxReconsumeTimes(annotation.maxReconsumeTimes())
                .payloadType(payloadType)
                .handlers(handlers)
                .build();
    }

    private List<RocketMQConsumerEndpoint.HandlerMethod> findHandlers(Class<?> consumerClass) {
        List<RocketMQConsumerEndpoint.HandlerMethod> handlers = new ArrayList<>();
        for (Method method : consumerClass.getMethods()) {
            RocketMQMessageHandler annotation = method.getAnnotation(RocketMQMessageHandler.class);
            if (annotation == null) {
                continue;
            }
            Class<?>[] parameterTypes = method.getParameterTypes();
            if (parameterTypes.length != 1) {
                throw new IllegalArgumentException("@RocketMQMessageHandler method must have exactly one parameter: " + method);
            }
            handlers.add(RocketMQConsumerEndpoint.HandlerMethod.builder()
                    .method(method)
                    .condition(annotation.condition())
                    .throwException(annotation.throwException())
                    .payloadType(parameterTypes[0])
                    .build());
        }
        return handlers;
    }

    private DefaultMQPushConsumer createConsumer(RocketMQConsumerEndpoint endpoint) throws MQClientException {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(endpoint.getConsumerGroup());
        consumer.setNamesrvAddr(resolveNameServer());
        consumer.setMessageModel(endpoint.getMessageModel() == RocketMQConsumer.MessageModel.BROADCASTING
                ? MessageModel.BROADCASTING : MessageModel.CLUSTERING);
        if (endpoint.getConsumeThreadMin() > 0) {
            consumer.setConsumeThreadMin(endpoint.getConsumeThreadMin());
        }
        if (endpoint.getConsumeThreadMax() > 0) {
            consumer.setConsumeThreadMax(endpoint.getConsumeThreadMax());
        }
        if (endpoint.getMaxReconsumeTimes() >= 0) {
            consumer.setMaxReconsumeTimes(endpoint.getMaxReconsumeTimes());
        }
        consumer.subscribe(endpoint.getTopic(), normalizeTag(endpoint.getTag()));
        MethodRocketMQMessageListener listener = new MethodRocketMQMessageListener(endpoint, objectMapper, beanFactory);
        if (endpoint.getConsumeMode() == ConsumeMode.ORDERLY) {
            consumer.registerMessageListener((org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly) listener);
        } else {
            consumer.registerMessageListener((org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently) listener);
        }
        consumer.start();
        return consumer;
    }

    private String normalizeTag(String tag) {
        if (!StringUtils.hasText(tag) || "default_tag".equals(tag)) {
            return "*";
        }
        return tag;
    }

    private String resolveNameServer() {
        String nameServer = environment.getProperty("rocketmq.name-server");
        if (!StringUtils.hasText(nameServer)) {
            nameServer = System.getenv("ROCKETMQ_NAME_SERVER");
        }
        if (!StringUtils.hasText(nameServer)) {
            throw new IllegalStateException("rocketmq.name-server must be configured");
        }
        return nameServer;
    }

    private static ObjectMapper defaultObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        return objectMapper;
    }

    @PreDestroy
    public void shutdown() {
        for (DefaultMQPushConsumer consumer : consumers) {
            consumer.shutdown();
        }
        consumers.clear();
    }
}
