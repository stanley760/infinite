package io.adana.infinite.framework.msg.rocketmq.registry;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * RocketMQ消费者Bean后置处理器
 * <p>
 * 在Bean初始化后，检查是否带有@RocketMQConsumer注解，
 * 如果有则注册到RocketMQConsumerRegistry。
 * </p>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "rocketmq.enhance.annotation",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class RocketMQConsumerBeanPostProcessor implements BeanPostProcessor {

    @Autowired
    private RocketMQConsumerRegistry registry;

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean.getClass().isAnnotationPresent(RocketMQConsumer.class)) {
            log.info("发现RocketMQ消费者Bean: {}, 开始注册...", beanName);
            try {
                registry.registerConsumer(bean, beanName);
                log.info("RocketMQ消费者Bean: {} 注册成功", beanName);
            } catch (Exception e) {
                log.error("RocketMQ消费者Bean: {} 注册失败", beanName, e);
            }
        }
        return bean;
    }
}
