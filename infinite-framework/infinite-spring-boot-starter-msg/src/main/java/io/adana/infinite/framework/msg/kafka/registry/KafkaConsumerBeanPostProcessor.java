package io.adana.infinite.framework.msg.kafka.registry;

import io.adana.infinite.framework.msg.kafka.annotation.consumer.KafkaConsumer;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.core.annotation.AnnotationUtils;

public class KafkaConsumerBeanPostProcessor implements BeanPostProcessor {

    private final KafkaConsumerRegistry registry;

    public KafkaConsumerBeanPostProcessor(KafkaConsumerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        Class<?> targetClass = AopProxyUtils.ultimateTargetClass(bean);
        if (AnnotationUtils.findAnnotation(targetClass, KafkaConsumer.class) != null) {
            registry.registerConsumer(bean, beanName);
        }
        return bean;
    }
}
