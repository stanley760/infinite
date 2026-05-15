package io.adana.infinite.framework.msg.rocketmq.annotation.consumer;

import io.adana.infinite.framework.msg.rocketmq.constant.RocketMQConstant;
import org.springframework.stereotype.Component;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * RocketMQ消费者注解
 * <p>
 * 使用此注解标记一个类作为RocketMQ消息消费者，自动注册监听器并消费消息。
 * 该类中可以使用{@link RocketMQMessageHandler}注解标记消息处理方法。
 * </p>
 *
 * <p>特性：</p>
 * <ul>
 *   <li>自动注册RocketMQ监听器容器</li>
 *   <li>支持集群模式和广播模式</li>
 *   <li>支持并发消费和顺序消费</li>
 *   <li>支持RocketMQ Broker重试机制</li>
 *   <li>支持处理方法条件表达式</li>
 * </ul>
 *
 * <p>示例：</p>
 * <pre>{@code
 * @RocketMQConsumer(
 *     topic = "user-topic",
 *     tag = "user-created || user-updated",
 *     consumerGroup = "user-consumer-group"
 * )
 * public class UserConsumer {
 *
 *     @RocketMQMessageHandler(condition = "#message.age > 18")
 *     public void handleUserCreated(UserMessage message) {
 *         // 只有age大于18的消息才会被处理
 *         System.out.println("收到用户创建消息: " + message);
 *     }
 *
 *     @RocketMQMessageHandler(throwException = false)
 *     public void handleUserUpdated(UserMessage message) {
 *         // 处理用户更新消息，不抛出异常
 *     }
 * }
 * }</pre>
 *
 * @author stanley
 * @version v1.0
 * @see RocketMQMessageHandler
 * @since 1.0.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface RocketMQConsumer {

    /**
     * RocketMQ Topic名称
     * <p>支持环境隔离，如果启用环境隔离，会自动添加环境后缀</p>
     * <p>例如：topic="user-topic"，environment="dev"，实际topic为"user-topic_dev"</p>
     * <p>如果不指定或指定为空字符串，将使用默认值：{@link RocketMQConstant#DEFAULT_TOPIC}</p>
     *
     * @return Topic名称
     */
    String topic() default RocketMQConstant.DEFAULT_TOPIC;

    /**
     * RocketMQ Tag名称
     * <p>默认为"*"，表示订阅所有tag</p>
     * <p>支持多个tag，使用"||"分隔，例如："tag1 || tag2 || tag3"</p>
     * <p>注意：多个tag之间是或关系，消息只要匹配其中一个tag即可被消费</p>
     * <p>如果不指定或指定为空字符串，将使用默认值：{@link RocketMQConstant#DEFAULT_TAG}</p>
     *
     * @return Tag名称
     */
    String tag() default RocketMQConstant.DEFAULT_TAG;

    /**
     * 消费者组名称
     * <p>支持环境隔离，如果启用环境隔离，会自动添加环境后缀</p>
     * <p>同一消费组内的消费者会负载均衡消费消息</p>
     *
     * @return 消费者组名称
     */
    String consumerGroup();

    /**
     * 消息模型
     * <p>CLUSTERING: 集群模式（默认）</p>
     * <p>一条消息只能被消费组内的一个消费者消费</p>
     * <p>BROADCASTING: 广播模式</p>
     * <p>一条消息会被消费组内的所有消费者消费</p>
     *
     * @return 消息模型
     */
    MessageModel messageModel() default MessageModel.CLUSTERING;

    /**
     * 消费线程最小数
     * <p>默认20</p>
     *
     * @return 消费线程最小数
     */
    int consumeThreadMin() default 20;

    /**
     * 消息线程最大数
     * <p>默认64</p>
     *
     * @return 消费线程最大数
     */
    int consumeThreadMax() default 64;

    /**
     * 最大重试消费次数
     * <p>默认-1，表示使用RocketMQ默认值（16次）</p>
     * <p>超过此次数后，消息将被进入死信队列（DLQ）</p>
     * <p>注意：这是RocketMQ broker层面的重试，不是自定义重试</p>
     *
     * @return 最大重试消费次数
     */
    int maxReconsumeTimes() default -1;

    /**
     * 是否按队列顺序消费。
     */
    boolean orderly() default false;

    /**
     * 消息模型枚举
     */
    enum MessageModel {
        /**
         * 集群模式
         * <p>一条消息只能被消费组内的一个消费者消费</p>
         * <p>适用于消息只需要被处理一次的场景</p>
         */
        CLUSTERING,

        /**
         * 广播模式
         * <p>一条消息会被消费组内的所有消费者消费</p>
         * <p>适用于需要所有消费者都处理同一条消息的场景</p>
         */
        BROADCASTING
    }
}
