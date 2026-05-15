package io.adana.infinite.framework.msg.kafka.registry;

public interface KafkaConsumerRegistry {

    void registerConsumer(Object consumerBean, String beanName);
}
