package io.adana.infinite.framework.msg.rocketmq.registry;

public interface RocketMQConsumerRegistry {

    void registerConsumer(Object consumerBean, String beanName);
}
