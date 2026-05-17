package io.adana.infinite.framework.msg.rocketmq.registry;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.annotation.AnnotationUtils;

public class RocketMQConsumerBeanPostProcessor implements BeanPostProcessor {

    private final RocketMQConsumerRegistry registry;

    public RocketMQConsumerBeanPostProcessor(RocketMQConsumerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        Class<?> targetClass = AopProxyUtils.ultimateTargetClass(bean);
        if (AnnotationUtils.findAnnotation(targetClass, RocketMQConsumer.class) != null) {
            registry.registerConsumer(bean, beanName);
        }
        return bean;
    }
}
