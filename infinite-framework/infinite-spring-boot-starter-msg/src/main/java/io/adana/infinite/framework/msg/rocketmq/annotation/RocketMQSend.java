package io.adana.infinite.framework.msg.rocketmq.annotation;

import io.adana.infinite.framework.msg.rocketmq.core.ExceptionPolicy;
import io.adana.infinite.framework.msg.rocketmq.core.SendMode;
import io.adana.infinite.framework.msg.rocketmq.core.SendTiming;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * RocketMQ 消息发送注解
 * <p>
 * 用于简化 RocketMQ 生产端发送逻辑,支持多种发送模式和高级特性:
 * - 同步/异步/单向/顺序/延迟/批量/事务发送
 * - Tag 过滤机制
 * - SpEL 表达式动态计算 topic、tag、payload
 * - 条件过滤和发送时机控制
 * - 灵活的异常处理策略
 * - 事务消息支持
 * </p>
 *
 * @author stanley
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQSend {

    /**
     * Topic 名称,支持 SpEL 表达式
     * 示例: "order-topic" 或 "#{T(com.example.Constant).TOPIC}"
     */
    String topic();

    /**
     * Tag 标签,用于消息过滤
     * 支持 SpEL 表达式
     * 示例: "created", "status-changed", "*"(所有)
     * <p>
     * RocketMQ 使用 Tag 进行消息过滤,消费者可以订阅特定 tag
     * </p>
     */
    String tag() default "";

    /**
     * 发送模式,默认为 SYNC
     * - SYNC: 同步发送,等待 broker 确认
     * - ASYNC: 异步发送,通过回调处理结果
     * - ONEWAY: 单向发送,不等待结果(最高吞吐)
     * - ORDERLY: 顺序发送,保证单 shard 内有序
     * - ORDERLY_ASYNC: 顺序异步发送
     * - DELAY: 延迟消息,需要指定 delayLevel
     * - BATCH: 批量发送,payload 必须是 List 类型
     * - TRANSACTION: 事务消息,需要实现 RocketMQLocalTransactionExecutor
     */
    SendMode mode() default SendMode.SYNC;

    /**
     * 消息 payload,支持 SpEL 表达式
     * 默认使用第一个参数 #p0
     * 示例: "#message", "#result.data", "#p1"
     */
    String payload() default "#p0";

    /**
     * 消息 key,用于业务标识和幂等性保证
     * 支持 SpEL 表达式
     * 示例: "#message.orderId", "#p0.getId()"
     * <p>
     * RocketMQ 使用 key 进行消息追踪和幂等判断,
     * 可以在控制台通过 key 查询消息
     * </p>
     */
    String key() default "";

    /**
     * 分片键,用于顺序消息
     * 支持 SpEL 表达式
     * 示例: "#message.orderId", "#message.userId"
     * <p>
     * RocketMQ 会将相同 shardingKey 的路由到同一队列,
     * 保证该队列内的消息顺序消费
     * </p>
     */
    String shardingKey() default "";

    /**
     * 条件表达式,支持 SpEL
     * 只有当表达式返回 true 时才发送消息
     * 示例: "#message.status != null", "#result.success"
     */
    String condition() default "";

    /**
     * 延迟级别,仅对 DELAY 模式有效
     * 取值范围: 1-18,分别对应不同的延迟时间
     * <p>
     * RocketMQ 预定义的延迟级别:
     * 1=1s, 2=5s, 3=10s, 4=30s, 5=1m, 6=2m, 7=3m, 8=4m, 9=5m,
     * 10=6m, 11=7m, 12=8m, 13=9m, 14=10m, 15=20m, 16=30m, 17=1h, 18=2h
     * </p>
     */
    int delayLevel() default 0;

    /**
     * 发送超时时间(毫秒)
     * 默认 3000ms
     */
    long timeout() default 3000;

    /**
     * 批量大小,仅对 BATCH 模式有效
     * <p>
     * RocketMQ 批量消息有大小限制(默认4MB),超过此值会自动分批发送
     * 设置为 0 表示不分批,一次性发送所有消息
     * </p>
     */
    int batchSize() default 0;

    /**
     * 异步回调 Bean 名称,用于 ASYNC 模式
     * Bean 类型必须是 org.apache.rocketmq.client.producer.SendCallback
     */
    String callbackBean() default "";

    /**
     * 事务参数,用于 TRANSACTION 模式
     * 支持 SpEL 表达式
     * <p>
     * 如果存在多个 RocketMQLocalTransactionExecutor,
     * 需要通过此参数指定使用哪个 executor
     * </p>
     */
    String transactionArg() default "";

    /**
     * 是否返回发送结果
     * - true: 返回 SendResult 或 null(ASYNC/ONEWAY)
     * - false: 返回原方法的返回值
     */
    boolean returnResult() default false;

    /**
     * 发送时机
     * - AFTER_RETURNING: 方法返回后立即发送(默认)
     * - AFTER_COMMIT: 事务提交后发送,仅在事务上下文中有效
     */
    SendTiming timing() default SendTiming.AFTER_RETURNING;

    /**
     * 异常处理策略
     * - THROW: 抛出异常(默认)
     * - LOG: 记录日志并吞掉异常
     * - IGNORE: 忽略异常,不做任何处理
     */
    ExceptionPolicy exceptionPolicy() default ExceptionPolicy.THROW;
}
