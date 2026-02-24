package io.adana.infinite.framework.msg.rocketmq.config;

import io.adana.infinite.framework.msg.rocketmq.aspect.RocketMQProducerAspect;
import io.adana.infinite.framework.msg.rocketmq.registry.DefaultRocketMQConsumerRegistry;
import io.adana.infinite.framework.msg.rocketmq.registry.RocketMQConsumerBeanPostProcessor;
import io.adana.infinite.framework.msg.rocketmq.registry.RocketMQConsumerRegistry;
import io.adana.infinite.framework.msg.rocketmq.strategy.impl.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ注解功能自动配置类
 * <p>
 * 负责注册所有注解相关的Bean，包括：
 * <ul>
 *   <li>生产者AOP切面</li>
 *   <li>消费者注册器和后置处理器</li>
 *   <li>所有消息发送策略</li>
 * </ul>
 * </p>
 *
 * <p>启用条件：</p>
 * <ul>
 *   <li>配置属性 rocketmq.enhance.annotation.enabled=true（默认为true）</li>
 *   <li>或者使用@Import手动导入此配置类</li>
 * </ul>
 *
 * <p>配置示例：</p>
 * <pre>{@code
 * # application.yml
 * rocketmq:
 *   enhance:
 *     annotation:
 *       enabled: true  # 默认为true，可以省略
 * }</pre>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Configuration
@ConditionalOnProperty(
        prefix = "rocketmq.enhance.annotation",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class RocketMQAnnotationConfiguration {

    /**
     * 注册生产者AOP切面
     */
    @Bean
    public RocketMQProducerAspect rocketMQProducerAspect() {
        return new RocketMQProducerAspect();
    }

    /**
     * 注册消费者注册器
     */
    @Bean
    public RocketMQConsumerRegistry rocketMQConsumerRegistry() {
        return new DefaultRocketMQConsumerRegistry();
    }

    /**
     * 注册消费者Bean后置处理器
     */
    @Bean
    public RocketMQConsumerBeanPostProcessor rocketMQConsumerBeanPostProcessor() {
        return new RocketMQConsumerBeanPostProcessor();
    }

    // ========== 注册所有消息发送策略 ==========

    /**
     * 同步消息发送策略
     */
    @Bean
    public SyncMessageProducerStrategy syncMessageSendStrategy() {
        return new SyncMessageProducerStrategy();
    }

    /**
     * 异步消息发送策略
     */
    @Bean
    public AsyncMessageProducerStrategy asyncMessageSendStrategy() {
        return new AsyncMessageProducerStrategy();
    }

    /**
     * 延迟消息发送策略
     */
    @Bean
    public DelayMessageProducerStrategy delayMessageSendStrategy() {
        return new DelayMessageProducerStrategy();
    }

    /**
     * 单向消息发送策略
     */
    @Bean
    public OneWayMessageProducerStrategy oneWayMessageSendStrategy() {
        return new OneWayMessageProducerStrategy();
    }

    /**
     * 顺序消息发送策略
     */
    @Bean
    public OrderlyMessageProducerStrategy orderlyMessageSendStrategy() {
        return new OrderlyMessageProducerStrategy();
    }

    /**
     * 事务消息发送策略
     */
    @Bean
    public TransactionMessageSendStrategy transactionMessageSendStrategy() {
        return new TransactionMessageSendStrategy();
    }

    /**
     * 批量消息发送策略
     */
    @Bean
    public BatchMessageProducerStrategy batchMessageSendStrategy() {
        return new BatchMessageProducerStrategy();
    }
}
