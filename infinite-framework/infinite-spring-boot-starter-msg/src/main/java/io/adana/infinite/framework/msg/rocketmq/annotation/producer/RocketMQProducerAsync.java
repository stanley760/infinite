package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;

import java.lang.annotation.*;

/**
 * RocketMQ异步发送消息注解
 * <p>
 * 使用此注解的方法在执行后会异步向RocketMQ发送消息。
 * 异步发送不会阻塞主线程，适合对响应时间要求高的场景。
 * </p>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @Service
 * public class UserService {
 *
 *     @RocketMQSendAsync(topic = "user-topic", tag = "user-updated")
 *     public void updateUserAsync(User user) {
 *         // 异步发送，立即返回
 *     }
 *
 *     @RocketMQSendAsync(
 *         topic = "notification-topic",
 *         tag = "email",
 *         callbackBean = "loggingSendCallback"
 *     )
 *     public void sendEmail(EmailMessage message) {
 *         // 使用自定义回调处理发送结果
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
public @interface RocketMQProducerAsync {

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
     * 自定义回调Bean名称
     * <p>为空时使用默认的日志回调，只记录发送结果</p>
     * <p>指定Bean名称时，该Bean必须实现{@link org.apache.rocketmq.client.producer.SendCallback}接口</p>
     *
     * @return 回调Bean名称
     */
    String callbackBean() default "";

    /**
     * 异常处理策略
     * <p>异步发送时，默认策略是LOG，因为异步异常无法直接向上抛出</p>
     *
     * @return 异常处理策略
     */
    ExceptionStrategy exceptionStrategy() default ExceptionStrategy.LOG;

    /**
     * 条件表达式
     * <p>支持SpEL表达式，只有条件满足时才发送消息</p>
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
         * 抛出异常（异步模式下不推荐，因为异常会在异步线程中抛出）
         */
        THROW,

        /**
         * 忽略异常
         */
        IGNORE,

        /**
         * 记录日志（推荐）
         */
        LOG
    }
}
