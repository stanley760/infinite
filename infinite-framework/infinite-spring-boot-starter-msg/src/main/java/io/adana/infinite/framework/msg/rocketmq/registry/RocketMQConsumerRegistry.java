package io.adana.infinite.framework.msg.rocketmq.registry;

import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import lombok.Getter;

import java.util.List;

/**
 * RocketMQ消费者注册器接口
 * <p>
 * 负责扫描和注册带有{@link io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer}注解的类，
 * 并创建相应的RocketMQ监听器容器。
 * </p>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
public interface RocketMQConsumerRegistry {

    /**
     * 注册消费者
     * <p>
     * 将带有@RocketMQConsumer注解的Bean注册到RocketMQ。
     * 会扫描类中的@RocketMQMessageHandler注解的方法，创建相应的监听器。
     * </p>
     *
     * @param consumerBean 消费者Bean对象
     * @param beanName     Bean名称
     */
    void registerConsumer(Object consumerBean, String beanName);

    /**
     * 获取所有已注册的消费者定义
     *
     * @return 消费者定义列表
     */
    List<ConsumerDefinition> getConsumers();

    /**
     * 消费者定义
     * <p>
     * 封装了消费者的配置信息
     * </p>
     */
    @Getter
    class ConsumerDefinition {
        private final Object consumerBean;
        private final String beanName;
        private final String topic;
        private final String tag;
        private final String consumerGroup;
        private final io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer.MessageModel messageModel;
        private final int consumeThreadMin;
        private final int consumeThreadMax;
        private final int maxReconsumeTimes;
        private final boolean enableCustomRetry;
        private final int maxRetryTimes;
        private final int retryDelaySeconds;
        private final java.lang.reflect.Method handlerMethod;
        private final Class<? extends BaseMQMessage> messageClass;

        public ConsumerDefinition(Object consumerBean, String beanName, String topic, String tag,
                                  String consumerGroup,
                                  io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer.MessageModel messageModel,
                                  int consumeThreadMin, int consumeThreadMax, int maxReconsumeTimes,
                                  boolean enableCustomRetry, int maxRetryTimes, int retryDelaySeconds,
                                  java.lang.reflect.Method handlerMethod, Class<? extends BaseMQMessage> messageClass) {
            this.consumerBean = consumerBean;
            this.beanName = beanName;
            this.topic = topic;
            this.tag = tag;
            this.consumerGroup = consumerGroup;
            this.messageModel = messageModel;
            this.consumeThreadMin = consumeThreadMin;
            this.consumeThreadMax = consumeThreadMax;
            this.maxReconsumeTimes = maxReconsumeTimes;
            this.enableCustomRetry = enableCustomRetry;
            this.maxRetryTimes = maxRetryTimes;
            this.retryDelaySeconds = retryDelaySeconds;
            this.handlerMethod = handlerMethod;
            this.messageClass = messageClass;
        }

    }
}
