package io.adana.infinite.framework.msg.rocketmq.strategy.impl;

import io.adana.infinite.framework.msg.rocketmq.Utils.MessageUtil;
import io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerBatch;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import org.apache.rocketmq.client.producer.SendCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量消息发送策略
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Component
public class BatchMessageProducerStrategy implements MessageProducerStrategy {

    private static final Logger log = LoggerFactory.getLogger(BatchMessageProducerStrategy.class);

    @Autowired
    private ApplicationContext applicationContext;

    @Override
    @SuppressWarnings("unchecked")
    public Object send(RocketMQRestTemplate template, String topic, String tag, BaseMQMessage message, Annotation[] annotations) {
        // 查找RocketMQSendBatch注解
        RocketMQProducerBatch batchAnnotation = MessageUtil.findAnnotation(annotations, RocketMQProducerBatch.class);
        if (batchAnnotation == null) {
            throw new IllegalArgumentException("Missing @RocketMQSendBatch annotation");
        }

        // 注意：这里的message实际上应该是一个List
        // 由于方法签名的限制，我们需要在AOP层面处理类型转换
        // 这里假设AOP已经将参数转换为List<BaseMQMessage>
        if (!(message instanceof List)) {
            throw new IllegalArgumentException("Batch message requires List<BaseMQMessage> parameter");
        }

        List<BaseMQMessage> messages = (List<BaseMQMessage>) message;

        // 获取批量大小限制
        int batchSize = batchAnnotation.batchSize();

        // 如果指定了批量大小，需要分批发送
        if (batchSize > 0 && messages.size() > batchSize) {
            sendBatches(template, topic, tag, messages, batchSize, batchAnnotation.callbackBean());
        } else {
            // 一次性发送
            sendSingleBatch(template, topic, tag, messages, batchAnnotation.callbackBean());
        }

        return null;
    }

    @Override
    public boolean supports(Annotation annotation) {
        return annotation instanceof RocketMQProducerBatch;
    }

    /**
     * 分批发送
     */
    private void sendBatches(RocketMQRestTemplate template, String topic, String tag,
                             List<BaseMQMessage> messages, int batchSize, String callbackBean) {
        List<List<BaseMQMessage>> batches = splitList(messages, batchSize);
        for (List<BaseMQMessage> batch : batches) {
            sendSingleBatch(template, topic, tag, batch, callbackBean);
        }
    }

    /**
     * 发送单批消息
     */
    private void sendSingleBatch(RocketMQRestTemplate template, String topic, String tag,
                                 List<BaseMQMessage> messages, String callbackBean) {
        SendCallback callback = createCallback(callbackBean);
        template.sendBatch(topic, tag, messages, callback);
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
                public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                    log.info("批量消息发送成功: {}", sendResult);
                }

                @Override
                public void onException(Throwable e) {
                    log.error("批量消息发送失败", e);
                }
            };
        }
    }

    /**
     * 将列表分割成多个批次
     */
    private <T> List<List<T>> splitList(List<T> list, int batchSize) {
        List<List<T>> batches = new ArrayList<>();
        for (int i = 0; i < list.size(); i += batchSize) {
            int end = Math.min(i + batchSize, list.size());
            batches.add(list.subList(i, end));
        }
        return batches;
    }

}
