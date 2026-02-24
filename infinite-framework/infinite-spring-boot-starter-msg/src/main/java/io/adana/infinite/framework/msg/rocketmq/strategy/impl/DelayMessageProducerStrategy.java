package io.adana.infinite.framework.msg.rocketmq.strategy.impl;

import io.adana.infinite.framework.msg.rocketmq.Utils.MessageUtil;
import io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerDelay;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;

/**
 * 延迟消息发送策略
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Component
public class DelayMessageProducerStrategy implements MessageProducerStrategy {

    @Override
    public Object send(RocketMQRestTemplate template, String topic, String tag, BaseMQMessage message, Annotation[] annotations) {
        // 查找RocketMQSendDelay注解
        RocketMQProducerDelay delayAnnotation = MessageUtil.findAnnotation(annotations, RocketMQProducerDelay.class);
        if (delayAnnotation == null) {
            throw new IllegalArgumentException("Missing @RocketMQProducerDelay annotation");
        }

        // 获取延迟等级
        int delayLevel = delayAnnotation.delayLevel();

        // 获取超时时间
        long timeout = delayAnnotation.timeout();

        // 获取是否返回结果
        boolean returnResult = delayAnnotation.returnResult();

        // 发送延迟消息
        SendResult sendResult = template.sendDelay(topic, tag, message, delayLevel, timeout);

        // 根据配置决定是否返回结果
        return returnResult ? sendResult : null;
    }

    @Override
    public boolean supports(Annotation annotation) {
        return annotation instanceof RocketMQProducerDelay;
    }


}
