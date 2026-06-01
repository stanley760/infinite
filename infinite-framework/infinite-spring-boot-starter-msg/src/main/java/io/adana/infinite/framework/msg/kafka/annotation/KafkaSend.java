package io.adana.infinite.framework.msg.kafka.annotation;

import io.adana.infinite.framework.msg.kafka.core.KafkaExceptionPolicy;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendMode;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendTiming;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Kafka 消息发送注解
 * <p>
 * 用于简化 Kafka 生产端发送逻辑,支持多种发送模式和高级特性:
 * - 同步/异步/单向/批量/事务发送
 * - SpEL 表达式动态计算 topic、key、payload
 * - 条件过滤和发送时机控制
 * - 灵活的异常处理策略
 * </p>
 *
 * @author stanley
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface KafkaSend {

    /**
     * Topic 名称,支持 SpEL 表达式
     * 示例: "order-topic" 或 "#{T(com.example.Constant).TOPIC}"
     */
    String topic();

    /**
     * 发送模式,默认为 SYNC
     * - SYNC: 同步发送,等待 broker 确认
     * - ASYNC: 异步发送,通过回调处理结果
     * - ONEWAY: 单向发送,不等待结果(最高吞吐)
     * - BATCH: 批量发送,payload 必须是 List 类型
     * - TRANSACTIONAL: 事务发送,需要配合 @Transactional 使用
     */
    KafkaSendMode mode() default KafkaSendMode.SYNC;

    /**
     * 消息 payload,支持 SpEL 表达式
     * 默认使用第一个参数 #p0
     * 示例: "#message", "#result.data", "#p1"
     */
    String payload() default "#p0";

    /**
     * 消息 key,用于分区路由和幂等性保证
     * 支持 SpEL 表达式
     * 示例: "#message.orderId", "#p0.getId()"
     * <p>
     * Kafka 使用 key 进行 partition 路由,相同 key 的消息进入同一 partition,
     * 保证单 partition 内的顺序性
     * </p>
     */
    String key() default "";

    /**
     * 指定 partition,如果不指定则根据 key 或轮询策略选择
     * 支持 SpEL 表达式
     * 注意: 如果同时指定了 key 和 partition,partition 优先
     */
    String partition() default "";

    /**
     * 条件表达式,支持 SpEL
     * 只有当表达式返回 true 时才发送消息
     * 示例: "#message.status != null", "#result.success"
     */
    String condition() default "";

    /**
     * 发送超时时间(毫秒),仅对 SYNC 模式有效
     * 默认 3000ms
     */
    long timeout() default 3000;

    /**
     * 异步回调 Bean 名称,用于 ASYNC 模式
     * Bean 类型必须是 BiConsumer<SendResult<String, Object>, Throwable>
     */
    String callbackBean() default "";

    /**
     * 是否返回发送结果
     * - true: 返回 SendResult 或 CompletableFuture
     * - false: 返回原方法的返回值
     */
    boolean returnResult() default false;

    /**
     * 发送时机
     * - AFTER_RETURNING: 方法返回后立即发送(默认)
     * - AFTER_COMMIT: 事务提交后发送,仅在事务上下文中有效
     */
    KafkaSendTiming timing() default KafkaSendTiming.AFTER_RETURNING;

    /**
     * 异常处理策略
     * - THROW: 抛出异常(默认)
     * - LOG: 记录日志并吞掉异常
     * - IGNORE: 忽略异常,不做任何处理
     */
    KafkaExceptionPolicy exceptionPolicy() default KafkaExceptionPolicy.THROW;
    
    /**
     * 事务 ID,用于 TRANSACTIONAL 模式
     * 如果不指定,使用 KafkaTemplate 配置的默认事务 ID
     */
    String transactionalId() default "";
}
