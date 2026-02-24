package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;

import java.lang.annotation.*;

/**
 * RocketMQ延迟消息发送注解
 * <p>
 * 使用此注解的方法在执行后会向RocketMQ发送延迟消息。
 * 延迟消息用于需要在指定时间后处理消息的场景，如订单超时取消。
 * </p>
 *
 * <p>延迟等级说明：</p>
 * <pre>
 * level 1:  1秒
 * level 2:  5秒
 * level 3:  10秒
 * level 4:  30秒
 * level 5:  1分钟
 * level 6:  2分钟
 * level 7:  3分钟
 * level 8:  4分钟
 * level 9:  5分钟
 * level 10: 6分钟
 * level 11: 7分钟
 * level 12: 8分钟
 * level 13: 9分钟
 * level 14: 10分钟
 * level 15: 20分钟
 * level 16: 30分钟
 * level 17: 1小时
 * level 18: 2小时
 * </pre>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @Service
 * public class OrderService {
 *
 *     @RocketMQSendDelay(
 *         topic = "order-topic",
 *         tag = "order-expire",
 *         delayLevel = 14  // 10分钟后
 *     )
 *     public void scheduleOrderExpire(OrderMessage message) {
 *         // 10分钟后发送消息，用于订单超时处理
 *     }
 * }
 * }</pre>
 *
 * @author stanley
 * @version v1.0
 * @see RocketMQProducer
 * @see RocketMQMessageHandler
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQProducerDelay {

    /**
     * RocketMQ Topic名称
     * <p>支持SpEL表达式，用法同{@link RocketMQProducer#topic()}</p>
     *
     * @return Topic名称或SpEL表达式
     */
    String topic();

    /**
     * RocketMQ Tag名称
     * <p>支持SpEL表达式，用法同{@link RocketMQProducer#tag()}</p>
     *
     * @return Tag名称或SpEL表达式
     */
    String tag() default "";

    /**
     * 延迟等级（1-18）
     * <p>具体延迟时间见类注释</p>
     *
     * @return 延迟等级
     */
    int delayLevel();

    /**
     * 消息发送超时时间（毫秒）
     *
     * @return 超时时间
     */
    long timeout() default 3000;

    /**
     * 是否返回发送结果
     * <p>用法同{@link RocketMQProducer#returnResult()}</p>
     *
     * @return 是否返回发送结果
     */
    boolean returnResult() default false;

    /**
     * 异常处理策略
     *
     * @return 异常处理策略
     */
    ExceptionStrategy exceptionStrategy() default ExceptionStrategy.THROW;

    /**
     * 条件表达式
     * <p>用法同{@link RocketMQProducer#condition()}</p>
     *
     * @return SpEL条件表达式
     */
    String condition() default "";

    /**
     * 异常处理策略枚举
     */
    enum ExceptionStrategy {
        /**
         * 抛出异常
         */
        THROW,

        /**
         * 忽略异常
         */
        IGNORE,

        /**
         * 记录日志
         */
        LOG
    }
}
