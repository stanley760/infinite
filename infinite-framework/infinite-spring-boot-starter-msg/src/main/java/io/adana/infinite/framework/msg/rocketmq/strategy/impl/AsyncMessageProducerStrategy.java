package io.adana.infinite.framework.msg.rocketmq.strategy.impl;

import io.adana.infinite.framework.msg.rocketmq.Utils.MessageUtil;
import io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerAsync;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;

/**
 * 异步消息发送策略
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Slf4j
@Component
public class AsyncMessageProducerStrategy implements MessageProducerStrategy {

    @Resource
    private ApplicationContext applicationContext;


    @Override
    public Object send(RocketMQRestTemplate template, String topic, String tag, BaseMQMessage message, Annotation[] annotations) {

        RocketMQProducerAsync sendAsyncAnnotation = MessageUtil.findAnnotation(annotations, RocketMQProducerAsync.class);
        if (sendAsyncAnnotation == null) {
            throw new IllegalArgumentException("Missing @RocketMQSendAsync annotation");
        }

        // 获取回调Bean名称
        String callbackBean = sendAsyncAnnotation.callbackBean();

        // 创建回调
        SendCallback callback = createCallback(callbackBean);

        // 发送异步消息
        template.sendAsync(topic, tag, message, callback);

        // 异步发送立即返回null
        return null;
    }

    @Override
    public boolean supports(Annotation annotation) {
        return annotation instanceof RocketMQProducerAsync;
    }

    /**
     * 创建回调对象
     */
    private SendCallback createCallback(String callbackBean) {
        if (callbackBean != null && !callbackBean.isEmpty()) {
            // 使用自定义回调
            return applicationContext.getBean(callbackBean, SendCallback.class);
        } else {
            // 使用默认的日志回调
            return new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("异步消息发送成功: {}", sendResult);
                }

                @Override
                public void onException(Throwable e) {
                    log.error("异步消息发送失败", e);
                }
            };
        }
    }


}
