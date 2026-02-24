package io.adana.infinite.framework.msg.rocketmq.strategy.impl;

import io.adana.infinite.framework.msg.rocketmq.Utils.MessageUtil;
import io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducer;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;

/**
 * 同步消息发送策略
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Component
public class SyncMessageProducerStrategy implements MessageProducerStrategy {

    @Override
    public Object send(RocketMQRestTemplate template, String topic, String tag, BaseMQMessage message, Annotation[] annotations) {
        // 查找RocketMQSend注解
        RocketMQProducer sendAnnotation = MessageUtil.findAnnotation(annotations, RocketMQProducer.class);
        if (sendAnnotation == null) {
            throw new IllegalArgumentException("Missing @RocketMQProducer annotation");
        }

        // 获取超时时间
        long timeout = sendAnnotation.timeout();

        // 获取是否返回结果
        boolean returnResult = sendAnnotation.returnResult();

        // 发送同步消息
        SendResult sendResult = template.send(topic, tag, message);

        // 根据配置决定是否返回结果
        return returnResult ? sendResult : null;
    }

    @Override
    public boolean supports(Annotation annotation) {
        return annotation instanceof RocketMQProducer;
    }
    

}
