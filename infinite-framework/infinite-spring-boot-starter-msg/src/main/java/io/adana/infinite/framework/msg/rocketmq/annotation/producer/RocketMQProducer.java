package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;

import java.lang.annotation.*;

/**
 * RocketMQ同步发送消息注解
 * <p>
 * 使用此注解的方法在执行后会自动向RocketMQ发送同步消息。
 * 支持SpEL表达式动态计算topic、tag和条件表达式。
 * </p>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @Service
 * public class UserService {
 *
 *     @RocketMQSend(topic = "user-topic", tag = "user-created")
 *     public SendResult createUser(User user) {
 *         // 业务逻辑
 *         return null; // 或返回SendResult
 *     }
 *
 *     @RocketMQSend(
 *         topic = "order-topic",
 *         tag = "order-created",
 *         condition = "#order.amount > 100"
 *     )
 *     public void createOrder(Order order) {
 *         // 只有订单金额大于100时才发送消息
 *     }
 * }
 * }</pre>
 *
 * @author stanley
 * @version v1.0
 * @see RocketMQSendAsync
 * @see RocketMQProducerDelay
 * @see RocketMQProducerOrderly
 * @see RocketMQMessageHandler
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQProducer {

    /**
     * RocketMQ Topic名称
     * <p>支持SpEL表达式，例如：</p>
     * <ul>
     *   <li>{@code "user-topic"} - 固定值</li>
     *   <li>{@code "#message.topic"} - 从参数对象获取</li>
     *   <li>{@code "@environment.getProperty('mq.topic')"} - 从配置获取</li>
     * </ul>
     *
     * @return Topic名称或SpEL表达式
     */
    String topic();

    /**
     * RocketMQ Tag名称
     * <p>默认为空字符串，表示不使用tag过滤</p>
     * <p>支持SpEL表达式，用法同topic()</p>
     *
     * @return Tag名称或SpEL表达式
     */
    String tag() default "";

    /**
     * 消息发送超时时间（毫秒）
     * <p>默认3000ms（3秒）</p>
     *
     * @return 超时时间（毫秒）
     */
    long timeout() default 3000;

    /**
     * 是否返回发送结果
     * <ul>
     *   <li>{@code false}: 方法返回值将被忽略，消息发送成功与否不影响方法执行</li>
     *   <li>{@code true}: 方法返回值类型必须是SendResult或void，会返回实际发送结果</li>
     * </ul>
     *
     * @return 是否返回发送结果
     */
    boolean returnResult() default false;

    /**
     * 异常处理策略
     * <p>当消息发送失败时的处理方式</p>
     *
     * @return 异常处理策略
     */
    ExceptionStrategy exceptionStrategy() default ExceptionStrategy.THROW;

    /**
     * 条件表达式
     * <p>支持SpEL表达式，只有条件满足时才发送消息</p>
     * <p>例如：</p>
     * <ul>
     *   <li>{@code "#message.status == 'NEW'"} - 消息状态为NEW时发送</li>
     *   <li>{@code "#user.age >= 18"} - 用户年龄大于等于18时发送</li>
     *   <li>{@code "#order.amount > 1000"} - 订单金额大于1000时发送</li>
     * </ul>
     *
     * @return SpEL条件表达式，空表示无条件发送
     */
    String condition() default "";

    /**
     * 异常处理策略枚举
     */
    enum ExceptionStrategy {
        /**
         * 抛出异常
         * <p>消息发送失败时会抛出运行时异常，中断方法执行</p>
         */
        THROW,

        /**
         * 忽略异常
         * <p>消息发送失败时会捕获异常但不记录日志，静默失败</p>
         */
        IGNORE,

        /**
         * 记录日志
         * <p>消息发送失败时会记录ERROR级别日志，但不抛出异常</p>
         */
        LOG
    }
}
