package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;

import java.lang.annotation.*;

/**
 * RocketMQ批量消息发送注解
 * <p>
 * 使用此注解的方法可以批量发送多条消息到RocketMQ。
 * 方法参数必须是{@link java.util.List}类型，List中的元素必须继承自{@link io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage}。
 * </p>
 *
 * <p>批量消息特点：</p>
 * <ul>
 *   <li>提高发送效率，减少网络请求次数</li>
 *   <li>一次发送多条消息，总大小不能超过4MB</li>
 *   <li>批量消息发送是异步的，不能保证消息的严格顺序</li>
 *   <li>如果批量发送失败，需要业务方处理重试逻辑</li>
 * </ul>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @Service
 * public class NotificationService {
 *
 *     @RocketMQSendBatch(
 *         topic = "notification-topic",
 *         tag = "batch",
 *         batchSize = 100
 *     )
 *     public void sendBatchNotifications(List<NotificationMessage> messages) {
 *         // 批量发送通知消息，最多100条
 *     }
 *
 *     @RocketMQSendBatch(
 *         topic = "log-topic",
 *         tag = "batch-log",
 *         callbackBean = "batchLogCallback",
 *         exceptionStrategy = ExceptionStrategy.LOG
 *     )
 *     public void sendBatchLogs(List<LogMessage> logs) {
 *         // 批量发送日志，失败只记录日志
 *     }
 * }
 * }</pre>
 *
 * @author stanley
 * @version v1.0
 * @see RocketMQProducer
 * @see RocketMQProducerAsync
 * @see RocketMQMessageHandler
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQProducerBatch {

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
     * 批量大小限制
     * <p>0表示不限制</p>
     * <p>非0时，如果List中的消息数量超过batchSize，会自动分批发送</p>
     * <p>注意：RocketMQ限制单次批量发送的总大小不能超过4MB</p>
     *
     * @return 批量大小限制
     */
    int batchSize() default 0;

    /**
     * 自定义回调Bean名称
     * <p>为空时使用默认的日志回调</p>
     * <p>指定Bean名称时，该Bean必须实现{@link org.apache.rocketmq.client.producer.SendCallback}接口</p>
     *
     * @return 回调Bean名称
     */
    String callbackBean() default "";

    /**
     * 异常处理策略
     * <p>批量消息默认使用LOG策略</p>
     *
     * @return 异常处理策略
     */
    ExceptionStrategy exceptionStrategy() default ExceptionStrategy.LOG;

    /**
     * 条件表达式
     * <p>支持SpEL表达式，只有条件满足时才发送消息</p>
     * <p>注意：condition在方法调用前执行，此时参数是整个List</p>
     * <p>例如：{@code "!#messages.isEmpty()"} - 列表不为空时发送</p>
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
