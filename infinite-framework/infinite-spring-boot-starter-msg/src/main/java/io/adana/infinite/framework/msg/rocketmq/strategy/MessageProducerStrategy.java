package io.adana.infinite.framework.msg.rocketmq.strategy;

import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.impl.*;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;

import java.lang.annotation.Annotation;

/**
 * RocketMQ消息发送策略接口
 * <p>
 * 定义了不同类型消息发送的统一接口，采用策略模式处理各种发送方式。
 * 每种发送方式（同步、异步、延迟、顺序、事务、批量）都有对应的策略实现。
 * </p>
 *
 * <p>实现类：</p>
 * <ul>
 *   <li>{@link SyncMessageProducerStrategy} - 同步发送</li>
 *   <li>{@link io.adana.infinite.framework.msg.rocketmq.strategy.impl.AsyncMessageProducerStrategy} - 异步发送</li>
 *   <li>{@link DelayMessageProducerStrategy} - 延迟消息</li>
 *   <li>{@link OneWayMessageProducerStrategy} - 单向消息</li>
 *   <li>{@link OrderlyMessageProducerStrategy} - 顺序消息</li>
 *   <li>{@link io.adana.infinite.framework.msg.rocketmq.strategy.impl.TransactionMessageSendStrategy} - 事务消息</li>
 *   <li>{@link BatchMessageProducerStrategy} - 批量消息</li>
 * </ul>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
public interface MessageProducerStrategy {

    /**
     * 发送消息
     * <p>
     * 根据注解类型和参数，调用相应的RocketMQRestTemplate方法发送消息。
     * </p>
     *
     * @param template    RocketMQ模板
     * @param topic       Topic名称
     * @param tag         Tag名称
     * @param message     消息对象
     * @param annotations 注解数组，包含发送相关的注解和参数信息
     * @return 发送结果（如果需要），可以是SendResult、void或其他类型
     * @throws Exception 发送失败时抛出异常
     */
    Object send(RocketMQRestTemplate template,
                String topic,
                String tag,
                BaseMQMessage message,
                Annotation[] annotations) throws Exception;

    /**
     * 判断是否支持该注解类型
     * <p>
     * 每个策略实现类只支持特定的注解类型。
     * </p>
     *
     * @param annotation 注解对象
     * @return true-支持，false-不支持
     */
    boolean supports(Annotation annotation);
}
