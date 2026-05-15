package io.adana.infinite.framework.msg.rocketmq.annotation.consumer;

import java.lang.annotation.*;

/**
 * RocketMQ消息处理方法注解
 * <p>
 * 使用在{@link RocketMQConsumer}注解的类中，标记消息处理方法。
 * 一个消费者类中可以有多个处理方法，会调用所有参数类型匹配且条件满足的方法。
 * </p>
 *
 * <p>特性：</p>
 * <ul>
 *   <li>支持SpEL表达式进行消息过滤</li>
 *   <li>支持异常是否触发RocketMQ重试</li>
 *   <li>方法参数类型即消息体反序列化目标类型</li>
 * </ul>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @RocketMQConsumer(
 *     topic = "order-topic",
 *     consumerGroup = "order-consumer-group"
 * )
 * public class OrderConsumer {
 *
 *     // 只处理金额大于100的订单
 *     @RocketMQMessageHandler(condition = "#message.amount > 100")
 *     public void handleLargeOrder(OrderMessage message) {
 *         System.out.println("处理大额订单: " + message);
 *     }
 *
 *     // 处理失败时不抛出异常，记录日志即可
 *     @RocketMQMessageHandler(throwException = false)
 *     public void handleSmallOrder(OrderMessage message) {
 *         System.out.println("处理小额订单: " + message);
 *     }
 *
 * }
 * }</pre>
 *
 * <p>方法签名要求：</p>
 * <ul>
 *   <li>方法必须有且只有一个参数</li>
 *   <li>参数类型必须能被全局ObjectMapper从消息体反序列化</li>
 *   <li>返回类型可以是void或任意类型（返回值会被忽略）</li>
 *   <li>方法可以抛出异常（根据throwException配置决定是否真的抛出）</li>
 * </ul>
 *
 * @author stanley
 * @version v1.0
 * @see RocketMQConsumer
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQMessageHandler {

    /**
     * 条件表达式
     * <p>支持SpEL表达式，用于消息过滤</p>
     * <p>只有满足条件的消息才会被此方法处理</p>
     * <p>如果不满足条件，消息会被忽略（不是重试）</p>
     * <p>常用的SpEL表达式示例：</p>
     * <ul>
     *   <li>{@code "#message.status == 'NEW'"} - 消息状态为NEW</li>
     *   <li>{@code "#message.amount > 1000"} - 金额大于1000</li>
     *   <li>{@code "#message.user.age >= 18"} - 嵌套对象属性访问</li>
     *   <li>{@code "#message.items.size() > 0"} - 集合大小判断</li>
     *   <li>{@code "#message.tags.contains('VIP')"} - 集合包含判断</li>
     * </ul>
     *
     * @return SpEL条件表达式，空表示不过滤
     */
    String condition() default "";

    /**
     * 是否抛出异常触发RocketMQ重试
     * <p>true: 方法抛出异常时，会触发RocketMQ的重试机制</p>
     * <p>false: 方法抛出异常时，会捕获异常并记录日志，不触发重试</p>
     *
     * @return 是否抛出异常
     */
    boolean throwException() default true;
}
