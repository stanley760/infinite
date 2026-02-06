package io.adana.infinite.framework.msg.rocketmq.strategy.impl;

import io.adana.infinite.framework.msg.rocketmq.Utils.MessageUtil;
import io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerTransaction;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import io.adana.infinite.framework.msg.rocketmq.template.TransactionSendResultCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;

/**
 * 事务消息发送策略
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Component
public class TransactionMessageSendStrategy implements MessageProducerStrategy {

    @Autowired
    private ApplicationContext applicationContext;

    @Override
    public Object send(RocketMQRestTemplate template, String topic, String tag, BaseMQMessage message, Annotation[] annotations) {
        // 查找RocketMQSendTransaction注解
        RocketMQProducerTransaction transactionAnnotation = MessageUtil.findAnnotation(annotations, RocketMQProducerTransaction.class);
        if (transactionAnnotation == null) {
            throw new IllegalArgumentException("Missing @RocketMQProducerTransaction annotation");
        }

        // 获取事务执行器Bean名称
        String transactionExecutor = transactionAnnotation.transactionExecutor();

        // 获取事务执行器（使用原始类型以避免泛型类型推断问题）
        @SuppressWarnings("rawtypes")
        TransactionSendResultCallback callback = applicationContext.getBean(transactionExecutor, TransactionSendResultCallback.class);

        // 发送事务消息
        template.sendTransaction(topic, tag, message, callback);

        // 事务消息不返回结果
        return null;
    }

    @Override
    public boolean supports(Annotation annotation) {
        return annotation instanceof RocketMQProducerTransaction;
    }


}
