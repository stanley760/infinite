package io.adana.infinite.framework.msg.rocketmq.registry;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer;
import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;
import io.adana.infinite.framework.msg.rocketmq.constant.RocketMQConstant;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.listener.AnnotationRocketMQListener;
import io.adana.infinite.framework.msg.rocketmq.listener.RocketMQConsumerAdapter;
import io.adana.infinite.framework.msg.rocketmq.validator.MessageTypeValidator;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.exception.MQClientException;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * RocketMQ消费者注册器默认实现
 * <p>
 * 负责扫描@RocketMQConsumer注解的类，提取消息处理方法，
 * 动态创建RocketMQ监听器并注册到Spring容器。
 * </p>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Slf4j
@Component
public class DefaultRocketMQConsumerRegistry implements RocketMQConsumerRegistry {

    private final List<ConsumerDefinition> consumers = new ArrayList<>();

    /**
     * 管理所有创建的 RocketMQ 消费者实例，用于应用关闭时优雅地关闭
     */
    private final List<DefaultMQPushConsumer> mqConsumers = new ArrayList<>();

    @Resource
    private ApplicationContext applicationContext;

    @Resource
    private org.springframework.core.env.Environment environment;

    @Override
    public void registerConsumer(Object consumerBean, String beanName) {
        Class<?> consumerClass = consumerBean.getClass();
        RocketMQConsumer consumerAnnotation = consumerClass.getAnnotation(RocketMQConsumer.class);

        if (consumerAnnotation == null) {
            log.warn("Bean {} 没有@RocketMQConsumer注解，跳过注册", beanName);
            return;
        }

        // 查找消息处理方法
        Method handlerMethod = findHandlerMethod(consumerClass);
        if (handlerMethod == null) {
            log.error("消费者类 {} 没有找到@RocketMQMessageHandler注解的方法", consumerClass.getName());
            throw new IllegalStateException("消费者类必须有@RocketMQMessageHandler注解的方法");
        }

        // 获取消息类型
        Class<? extends BaseMQMessage> messageClass = getMessageClass(handlerMethod);

        // 获取并规范化 topic 和 tag
        String[] normalized = MessageTypeValidator.normalizeTopicAndTag(
                consumerAnnotation.topic(),
                consumerAnnotation.tag()
        );
        String normalizedTopic = normalized[0];
        String normalizedTag = normalized[1];

        // 获取消息类型（序列化方式）
        String messageType = consumerAnnotation.messageType();
        if (messageType == null || messageType.trim().isEmpty()) {
            messageType = RocketMQConstant.MESSAGE_TYPE_JSON;
            log.debug("消费者 {} 未指定消息类型，使用默认值: JSON", beanName);
        }

        // 验证消息类型是否有效
        if (!MessageTypeValidator.isValidMessageType(messageType)) {
            log.warn("消费者 {} 指定了无效的消息类型: {}, 使用默认值: JSON",
                    beanName, messageType);
            messageType = RocketMQConstant.MESSAGE_TYPE_JSON;
        }

        // 创建消费者定义
        ConsumerDefinition definition = new ConsumerDefinition(
                consumerBean,
                beanName,
                normalizedTopic,
                normalizedTag,
                consumerAnnotation.consumerGroup(),
                consumerAnnotation.messageModel(),
                consumerAnnotation.consumeThreadMin(),
                consumerAnnotation.consumeThreadMax(),
                consumerAnnotation.maxReconsumeTimes(),
                consumerAnnotation.enableCustomRetry(),
                consumerAnnotation.maxRetryTimes(),
                consumerAnnotation.retryDelaySeconds(),
                handlerMethod,
                messageClass
        );

        // 设置消息类型到定义中（可能需要扩展 ConsumerDefinition 类）

        consumers.add(definition);

        // 创建并注册监听器，传入消息类型
        createAndRegisterListener(definition, messageType);

        log.info("消费者 {} 注册成功，topic={}, tag={}, consumerGroup={}",
                beanName, consumerAnnotation.topic(), consumerAnnotation.tag(), consumerAnnotation.consumerGroup());
    }

    @Override
    public List<ConsumerDefinition> getConsumers() {
        return new ArrayList<>(consumers);
    }

    /**
     * 查找消息处理方法
     */
    private Method findHandlerMethod(Class<?> consumerClass) {
        Method[] methods = consumerClass.getMethods();
        for (Method method : methods) {
            if (method.isAnnotationPresent(RocketMQMessageHandler.class)) {
                // 验证方法签名
                validateHandlerMethod(method);
                return method;
            }
        }
        return null;
    }

    /**
     * 验证处理方法签名
     */
    private void validateHandlerMethod(Method method) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        if (parameterTypes.length != 1) {
            throw new IllegalArgumentException("消息处理方法必须有且只有一个参数");
        }

        if (!BaseMQMessage.class.isAssignableFrom(parameterTypes[0])) {
            throw new IllegalArgumentException("消息处理方法的参数必须继承自BaseMQMessage");
        }
    }

    /**
     * 获取消息类型
     */
    @SuppressWarnings("unchecked")
    private Class<? extends BaseMQMessage> getMessageClass(Method method) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        return (Class<? extends BaseMQMessage>) parameterTypes[0];
    }

    /**
     * 创建并注册监听器
     * <p>
     * 创建 AnnotationRocketMQListener 实例并注册为 Spring Bean
     * 同时创建 RocketMQ 原生消费者实例并启动
     * </p>
     */
    private void createAndRegisterListener(ConsumerDefinition definition, String messageType) {
        try {
            // 创建监听器Bean名称
            String listenerBeanName = definition.getBeanName() + "RocketMQListener";

            // 获取 Name Server 地址（从配置或环境变量获取）
            AnnotationRocketMQListener<BaseMQMessage> listener = getBaseMQMessageAnnotationRocketMQListener(definition);

            // 动态注册Bean
            DefaultListableBeanFactory beanFactory =
                    (DefaultListableBeanFactory) applicationContext.getAutowireCapableBeanFactory();

            beanFactory.registerSingleton(listenerBeanName, listener);

            // 获取Bean以触发初始化
            applicationContext.getBean(listenerBeanName);

            log.info("监听器 {} 创建并注册成功", listenerBeanName);

            // 创建 RocketMQ 消费者适配器，传入消息类型
            RocketMQConsumerAdapter adapter = new RocketMQConsumerAdapter(
                    listener,
                    definition.getMessageClass(),
                    messageType
            );

            // 创建并启动 RocketMQ 消费者
            DefaultMQPushConsumer consumer = createAndStartMQConsumer(definition, adapter);

            // 将消费者添加到列表中，用于后续管理
            mqConsumers.add(consumer);

            log.info("RocketMQ消费者 {} 启动成功，topic={}, consumerGroup={}, messageType={}",
                    definition.getBeanName(), definition.getTopic(), definition.getConsumerGroup(), messageType);

        } catch (Exception e) {
            log.error("创建监听器失败: {}", definition.getBeanName(), e);
            throw new RuntimeException("创建监听器失败", e);
        }
    }

    /**
     * 创建并启动 RocketMQ 消费者
     */
    private DefaultMQPushConsumer createAndStartMQConsumer(
            ConsumerDefinition definition,
            RocketMQConsumerAdapter adapter) throws MQClientException {

        String nameServer = getNameServer();
        String consumerGroup = definition.getConsumerGroup();
        String topic = definition.getTopic();
        String tag = definition.getTag();

        // 创建消费者实例
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(consumerGroup);
        consumer.setNamesrvAddr(nameServer);

        // 设置消费线程数
        if (definition.getConsumeThreadMin() > 0) {
            consumer.setConsumeThreadMin(definition.getConsumeThreadMin());
        }
        if (definition.getConsumeThreadMax() > 0) {
            consumer.setConsumeThreadMax(definition.getConsumeThreadMax());
        }

        // 设置最大重试次数
        if (definition.getMaxReconsumeTimes() > 0) {
            consumer.setMaxReconsumeTimes(definition.getMaxReconsumeTimes());
        }

        // 订阅 Topic 和 Tag
        String subscription = "*".equals(tag) || tag.isEmpty() ? "*" : tag;
        consumer.subscribe(topic, subscription);

        // 注册消息监听器
        consumer.registerMessageListener(adapter);

        // 启动消费者
        consumer.start();

        log.info("RocketMQ消费者启动成功: consumerGroup={}, topic={}, tag={}",
                consumerGroup, topic, tag);

        return consumer;
    }

    /**
     * 应用关闭时优雅地关闭所有 RocketMQ 消费者
     */
    @PreDestroy
    public void shutdown() {
        log.info("开始关闭所有RocketMQ消费者...");

        for (DefaultMQPushConsumer consumer : mqConsumers) {
            try {
                consumer.shutdown();
                log.info("RocketMQ消费者 {} 已关闭", consumer.getConsumerGroup());
            } catch (Exception e) {
                log.error("关闭RocketMQ消费者 {} 失败", consumer.getConsumerGroup(), e);
            }
        }

        mqConsumers.clear();
        log.info("所有RocketMQ消费者已关闭");
    }

    private AnnotationRocketMQListener<BaseMQMessage> getBaseMQMessageAnnotationRocketMQListener(ConsumerDefinition definition) {
        String nameServer = getNameServer();

        // 获取处理方法上的异常处理配置
        RocketMQMessageHandler handlerAnnotation = definition.getHandlerMethod()
                .getAnnotation(RocketMQMessageHandler.class);

        boolean throwException = handlerAnnotation != null && handlerAnnotation.throwException();
        Boolean enableRetry = null;  // null表示使用类级别配置

        if (handlerAnnotation != null && handlerAnnotation.enableRetry()) {
            enableRetry = handlerAnnotation.enableRetry();
        }

        // 创建监听器实例
        return new AnnotationRocketMQListener<>(
                nameServer,
                definition.getTopic(),
                definition.getConsumerGroup(),
                definition.getConsumerBean(),
                definition.getHandlerMethod(),
                definition.getTag(),
                throwException,
                enableRetry
        );
    }

    /**
     * 获取 Name Server 地址
     * <p>
     * 优先从 RocketMQ Spring Boot Starter 配置中获取（rocketmq.name-server）
     * </p>
     */
    private String getNameServer() {
        // 优先从 Spring 配置中读取（rocketmq.name-server）
        String nameServer = environment.getProperty("rocketmq.name-server");

        if (nameServer == null) {
            // 尝试从环境变量获取
            nameServer = System.getenv("ROCKETMQ_NAME_SERVER");
        }

        if (nameServer == null) {
            // 尝试从系统属性获取
            nameServer = System.getProperty("rocketmq.name-server");
        }

        if (nameServer == null) {
            // 使用默认值
            nameServer = "localhost:9876";
            log.warn("未配置RocketMQ Name Server地址，使用默认值: {}", nameServer);
        }

        return nameServer;
    }
}
