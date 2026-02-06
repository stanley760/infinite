package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;

import java.lang.annotation.*;

/**
 * RocketMQ单向消息发送注解
 * <p>
 * 使用此注解的方法在执行后会向RocketMQ发送单向消息。
 * 单向消息发送不关心发送结果，不保证消息一定送达，只负责发送。
 * </p>
 *
 * <p>特点：</p>
 * <ul>
 *   <li>发送效率最高，延迟最低</li>
 *   <li>不返回发送结果，无法获知消息是否成功发送</li>
 *   <li>适用于对可靠性要求不高的场景，如日志收集、统计数据等</li>
 *   <li>发送过程只负责发送消息，不等待服务器响应</li>
 * </ul>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @Service
 * public class LogService {
 *
 *     @RocketMQSendOneWay(topic = "log-topic", tag = "access-log")
 *     public void sendAccessLog(LogMessage log) {
 *         // 单向发送日志，不关心发送结果
 *     }
 * }
 * }</pre>
 *
 * @author stanley
 * @version v1.0
 * @see RocketMQProducer
 * @see RocketMQSendAsync
 * @see RocketMQMessageHandler
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQProducerOneWay {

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
     * 异常处理策略
     * <p>单向消息默认使用LOG策略，记录错误但不影响主流程</p>
     *
     * @return 异常处理策略
     */
    ExceptionStrategy exceptionStrategy() default ExceptionStrategy.LOG;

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
         * 记录日志（推荐）
         */
        LOG
    }
}
