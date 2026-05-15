package io.adana.infinite.framework.msg.rocketmq.registry;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer;
import org.springframework.beans.factory.config.BeanPostProcessor;

public class RocketMQConsumerBeanPostProcessor implements BeanPostProcessor {

    private final RocketMQConsumerRegistry registry;

    public RocketMQConsumerBeanPostProcessor(RocketMQConsumerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        Class<?> targetClass = bean.getClass();
        if (targetClass.isAnnotationPresent(RocketMQConsumer.class)) {
            registry.registerConsumer(bean, beanName);
        }
        return bean;
    }
}
