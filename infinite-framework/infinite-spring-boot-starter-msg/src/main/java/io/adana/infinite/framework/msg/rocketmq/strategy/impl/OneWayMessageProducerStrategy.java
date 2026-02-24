package io.adana.infinite.framework.msg.rocketmq.strategy.impl;

import io.adana.infinite.framework.msg.rocketmq.Utils.MessageUtil;
import io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerOneWay;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;

/**
 * 单向消息发送策略
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Component
public class OneWayMessageProducerStrategy implements MessageProducerStrategy {

    @Override
    public Object send(RocketMQRestTemplate template, String topic, String tag, BaseMQMessage message, Annotation[] annotations) {
        // 查找RocketMQSendOneWay注解
        RocketMQProducerOneWay oneWayAnnotation = MessageUtil.findAnnotation(annotations, RocketMQProducerOneWay.class);
        if (oneWayAnnotation == null) {
            throw new IllegalArgumentException("Missing @RocketMQProducerOneWay annotation");
        }

        // 发送单向消息
        template.sendOneWay(topic, tag, message);

        // 单向消息不返回结果
        return null;
    }

    @Override
    public boolean supports(Annotation annotation) {
        return annotation instanceof RocketMQProducerOneWay;
    }


}
