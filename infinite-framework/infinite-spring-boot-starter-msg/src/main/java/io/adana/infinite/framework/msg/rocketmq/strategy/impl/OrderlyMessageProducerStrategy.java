package io.adana.infinite.framework.msg.rocketmq.strategy.impl;

import io.adana.infinite.framework.msg.rocketmq.Utils.MessageUtil;
import io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerOrderly;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;

/**
 * 顺序消息发送策略
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Component
public class OrderlyMessageProducerStrategy implements MessageProducerStrategy {

    private static final Logger log = LoggerFactory.getLogger(OrderlyMessageProducerStrategy.class);

    @Autowired
    private ApplicationContext applicationContext;

    @Override
    public Object send(RocketMQRestTemplate template, String topic, String tag, BaseMQMessage message, Annotation[] annotations) {
        // 查找RocketMQSendOrderly注解
        RocketMQProducerOrderly orderlyAnnotation = MessageUtil.findAnnotation(annotations, RocketMQProducerOrderly.class);
        if (orderlyAnnotation == null) {
            throw new IllegalArgumentException("Missing @RocketMQProducerOrderly annotation");
        }

        // 获取分片键（从注解的额外参数中获取，需要AOP传递）
        // 这里暂时使用message的key作为shardingKey
        String shardingKey = message.getKey();

        // 判断是同步还是异步
        boolean async = orderlyAnnotation.async();

        // 获取超时时间
        long timeout = orderlyAnnotation.timeout();

        // 获取是否返回结果
        boolean returnResult = orderlyAnnotation.returnResult();

        if (async) {
            // 异步顺序发送
            String callbackBean = orderlyAnnotation.callbackBean();
            SendCallback callback = createCallback(callbackBean);
            template.sendOrderlyAsync(topic, tag, message, shardingKey, callback);
            return null;
        } else {
            // 同步顺序发送
            SendResult sendResult = template.sendOrderly(topic, tag, message, shardingKey);
            return returnResult ? sendResult : null;
        }
    }

    @Override
    public boolean supports(Annotation annotation) {
        return annotation instanceof RocketMQProducerOrderly;
    }

    /**
     * 创建回调对象
     */
    private SendCallback createCallback(String callbackBean) {
        if (callbackBean != null && !callbackBean.isEmpty()) {
            return applicationContext.getBean(callbackBean, SendCallback.class);
        } else {
            return new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("异步顺序消息发送成功: {}", sendResult);
                }

                @Override
                public void onException(Throwable e) {
                    log.error("异步顺序消息发送失败", e);
                }
            };
        }
    }

}
