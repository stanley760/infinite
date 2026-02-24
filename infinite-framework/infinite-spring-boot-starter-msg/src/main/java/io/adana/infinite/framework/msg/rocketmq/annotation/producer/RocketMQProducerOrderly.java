package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;

import java.lang.annotation.*;

/**
 * RocketMQ顺序消息发送注解
 * <p>
 * 使用此注解的方法在执行后会向RocketMQ发送顺序消息。
 * 顺序消息保证同一个shardingKey的消息按照发送顺序进行消费。
 * </p>
 *
 * <p>应用场景：</p>
 * <ul>
 *   <li>订单状态变更：需要严格按照订单ID顺序处理</li>
 *   <li>库存操作：同一商品的库存操作需要顺序执行</li>
 *   <li>金融交易：同一账户的交易需要按时间顺序处理</li>
 * </ul>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @Service
 * public class OrderService {
 *
 *     @RocketMQSendOrderly(
 *         topic = "order-topic",
 *         tag = "order-created",
 *         shardingKey = "#message.userId"  // 按用户ID分片，同一用户的消息顺序消费
 *     )
 *     public void createOrder(OrderMessage message) {
 *         // 业务逻辑
 *     }
 *
 *     @RocketMQSendOrderly(
 *         topic = "order-topic",
 *         tag = "order-updated",
 *         shardingKey = "#p0.orderId",
 *         async = true,
 *         callbackBean = "orderlyCallback"
 *     )
 *     public void updateOrderAsync(OrderMessage message) {
 *         // 异步顺序发送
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
public @interface RocketMQProducerOrderly {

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
     * 分片键（Sharding Key）
     * <p>用于将消息路由到相同的队列，保证顺序消费</p>
     * <p>支持SpEL表达式，例如：</p>
     * <ul>
     *   <li>{@code "#message.userId"} - 从消息对象的userId字段获取</li>
     *   <li>{@code "#p0.orderId"} - 从第一个参数的orderId字段获取</li>
     *   <li>{@code "#user.id"} - 从参数对象的id字段获取</li>
     * </ul>
     *
     * @return 分片键SpEL表达式
     */
    String shardingKey();

    /**
     * 是否异步发送
     * <p>true: 使用异步方式发送顺序消息</p>
     * <p>false: 使用同步方式发送顺序消息</p>
     *
     * @return 是否异步发送
     */
    boolean async() default false;

    /**
     * 异步发送时的回调Bean名称
     * <p>只有async=true时生效</p>
     * <p>该Bean必须实现{@link org.apache.rocketmq.client.producer.SendCallback}接口</p>
     *
     * @return 回调Bean名称
     */
    String callbackBean() default "";

    /**
     * 消息发送超时时间（毫秒）
     * <p>只对同步发送生效</p>
     *
     * @return 超时时间
     */
    long timeout() default 3000;

    /**
     * 是否返回发送结果
     * <p>只对同步发送生效，用法同{@link RocketMQProducer#returnResult()}</p>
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
