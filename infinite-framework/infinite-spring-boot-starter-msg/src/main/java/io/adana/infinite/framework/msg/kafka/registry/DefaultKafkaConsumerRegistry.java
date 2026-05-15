package io.adana.infinite.framework.msg.kafka.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.adana.infinite.framework.msg.kafka.annotation.consumer.KafkaConsumer;
import io.adana.infinite.framework.msg.kafka.annotation.consumer.KafkaMessageHandler;
import io.adana.infinite.framework.msg.kafka.config.KafkaEnhanceProperties;
import io.adana.infinite.framework.msg.kafka.consumer.KafkaConsumerEndpoint;
import io.adana.infinite.framework.msg.kafka.consumer.MethodKafkaMessageListener;
import io.adana.infinite.framework.msg.kafka.core.KafkaDestinationResolver;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.AcknowledgingMessageListener;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Slf4j
public class DefaultKafkaConsumerRegistry implements KafkaConsumerRegistry, BeanFactoryAware {

    private final KafkaDestinationResolver destinationResolver;
    private final KafkaEnhanceProperties enhanceProperties;
    private final KafkaProperties kafkaProperties;
    private final ObjectMapper objectMapper;
    private final ConsumerFactory<String, Object> consumerFactory;
    private final List<ConcurrentMessageListenerContainer<String, Object>> containers = new ArrayList<>();
    private BeanFactory beanFactory;

    public DefaultKafkaConsumerRegistry(KafkaDestinationResolver destinationResolver,
                                        KafkaEnhanceProperties enhanceProperties,
                                        KafkaProperties kafkaProperties,
                                        ObjectProvider<ObjectMapper> objectMapperProvider,
                                        ObjectProvider<ConsumerFactory<String, Object>> consumerFactoryProvider) {
        this.destinationResolver = destinationResolver;
        this.enhanceProperties = enhanceProperties;
        this.kafkaProperties = kafkaProperties;
        this.objectMapper = objectMapperProvider.getIfAvailable(ObjectMapper::new);
        this.consumerFactory = consumerFactoryProvider.getIfAvailable(this::defaultConsumerFactory);
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    @Override
    public void registerConsumer(Object consumerBean, String beanName) {
        Class<?> targetClass = AopProxyUtils.ultimateTargetClass(consumerBean);
        KafkaConsumer annotation = AnnotationUtils.findAnnotation(targetClass, KafkaConsumer.class);
        if (annotation == null) {
            throw new IllegalStateException("@KafkaConsumer annotation not found: " + beanName);
        }
        KafkaConsumerEndpoint endpoint = buildEndpoint(consumerBean, beanName, targetClass, annotation);
        ConcurrentMessageListenerContainer<String, Object> container = createContainer(endpoint);
        containers.add(container);
        if (endpoint.isAutoStartup()) {
            container.start();
        }
        log.info("Kafka consumer registered, bean={}, topics={}, group={}, concurrency={}",
                beanName, String.join(",", endpoint.getTopics()), endpoint.getConsumerGroup(), endpoint.getConcurrency());
    }

    private KafkaConsumerEndpoint buildEndpoint(Object bean, String beanName, Class<?> targetClass, KafkaConsumer annotation) {
        List<KafkaConsumerEndpoint.HandlerMethod> handlers = findHandlers(targetClass);
        if (handlers.isEmpty()) {
            throw new IllegalStateException("@KafkaConsumer bean must declare at least one @KafkaMessageHandler method: " + beanName);
        }
        Class<?> payloadType = handlers.stream()
                .map(KafkaConsumerEndpoint.HandlerMethod::getPayloadType)
                .min(Comparator.comparing(Class::getName))
                .orElseThrow();
        String[] topics = new String[annotation.topics().length];
        for (int i = 0; i < annotation.topics().length; i++) {
            topics[i] = destinationResolver.topic(annotation.topics()[i]);
        }

        int concurrency = annotation.concurrency() > 0
                ? annotation.concurrency()
                : enhanceProperties.getConsumer().getConcurrency();

        return KafkaConsumerEndpoint.builder()
                .bean(bean)
                .beanName(beanName)
                .topics(topics)
                .consumerGroup(destinationResolver.consumerGroup(annotation.consumerGroup()))
                .concurrency(Math.max(1, concurrency))
                .autoStartup(annotation.autoStartup())
                .ackOnNoMatchedHandler(annotation.ackOnNoMatchedHandler())
                .payloadType(payloadType)
                .handlers(handlers)
                .build();
    }

    private List<KafkaConsumerEndpoint.HandlerMethod> findHandlers(Class<?> consumerClass) {
        List<KafkaConsumerEndpoint.HandlerMethod> handlers = new ArrayList<>();
        for (Method method : consumerClass.getMethods()) {
            KafkaMessageHandler annotation = method.getAnnotation(KafkaMessageHandler.class);
            if (annotation == null) {
                continue;
            }
            Class<?>[] parameterTypes = method.getParameterTypes();
            if (parameterTypes.length != 1) {
                throw new IllegalArgumentException("@KafkaMessageHandler method must have exactly one parameter: " + method);
            }
            handlers.add(KafkaConsumerEndpoint.HandlerMethod.builder()
                    .method(method)
                    .condition(annotation.condition())
                    .throwException(annotation.throwException())
                    .payloadType(parameterTypes[0])
                    .build());
        }
        return handlers;
    }

    private ConcurrentMessageListenerContainer<String, Object> createContainer(KafkaConsumerEndpoint endpoint) {
        ContainerProperties containerProperties = new ContainerProperties(endpoint.getTopics());
        containerProperties.setGroupId(endpoint.getConsumerGroup());
        containerProperties.setAckMode(ContainerProperties.AckMode.MANUAL);

        MethodKafkaMessageListener listener = new MethodKafkaMessageListener(endpoint, objectMapper, beanFactory);
        containerProperties.setMessageListener((AcknowledgingMessageListener<String, Object>) listener::onMessage);

        ConcurrentMessageListenerContainer<String, Object> container =
                new ConcurrentMessageListenerContainer<>(consumerFactory, containerProperties);
        container.setConcurrency(endpoint.getConcurrency());
        container.setAutoStartup(endpoint.isAutoStartup());
        container.setBeanName(endpoint.getBeanName() + "KafkaContainer");
        return container;
    }

    private ConsumerFactory<String, Object> defaultConsumerFactory() {
        Map<String, Object> properties = kafkaProperties.buildConsumerProperties(null);
        properties.putIfAbsent(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        return new DefaultKafkaConsumerFactory<>(properties);
    }

    @PreDestroy
    public void shutdown() {
        for (ConcurrentMessageListenerContainer<String, Object> container : containers) {
            container.stop();
        }
        containers.clear();
    }
}
