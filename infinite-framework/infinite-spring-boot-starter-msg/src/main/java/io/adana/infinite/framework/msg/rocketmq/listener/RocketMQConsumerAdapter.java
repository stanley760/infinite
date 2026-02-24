package io.adana.infinite.framework.msg.rocketmq.listener;

import com.alibaba.fastjson.JSON;
import io.adana.infinite.framework.msg.rocketmq.constant.RocketMQConstant;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.validator.MessageTypeValidator;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.common.message.MessageExt;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * RocketMQ 消费者适配器
 * <p>
 * 这个类实现了 RocketMQ 的 {@link MessageListenerConcurrently} 接口，
 * 作为 RocketMQ 原生监听器和我们的 {@link RocketMQMessageListener} 之间的桥梁。
 * </p>
 * <p>
 * 它负责：
 * 1. 接收 RocketMQ 的原始消息
 * 2. 将消息反序列化为业务对象
 * 3. 调用 {@link RocketMQMessageListener#dispatchMessage} 方法处理消息
 * 4. 返回消费状态给 RocketMQ
 * </p>
 *
 * @param <T> 消息类型，必须继承自 {@link BaseMQMessage}
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Slf4j
public class RocketMQConsumerAdapter<T extends BaseMQMessage> implements MessageListenerConcurrently {

    private final RocketMQMessageListener<T> listener;

    /**
     * 获取消息类型
     */
    @Getter
    private final Class<T> messageClass;

    /**
     * 消息类型（TEXT/JSON/BINARY）
     */
    @Getter
    private final String messageType;

    /**
     * 创建适配器
     *
     * @param listener     实际的消息监听器
     * @param messageClass 消息的类型
     * @param messageType  消息序列化类型
     */
    public RocketMQConsumerAdapter(RocketMQMessageListener<T> listener,
                                   Class<T> messageClass,
                                   String messageType) {
        this.listener = listener;
        this.messageClass = messageClass;

        // 使用默认的消息类型（如果未指定）
        if (messageType == null || messageType.trim().isEmpty()) {
            this.messageType = RocketMQConstant.MESSAGE_TYPE_JSON;
            log.debug("消息类型未指定，使用默认值: JSON");
        } else if (!MessageTypeValidator.isValidMessageType(messageType)) {
            this.messageType = RocketMQConstant.MESSAGE_TYPE_JSON;
            log.warn("无效的消息类型: {}, 使用默认值: JSON", messageType);
        } else {
            this.messageType = messageType;
            log.debug("使用消息类型: {}", messageType);
        }
    }

    @Override
    public ConsumeConcurrentlyStatus consumeMessage(
            List<MessageExt> msgExts,
            ConsumeConcurrentlyContext context) {

        try {
            // 处理每条消息
            for (MessageExt msg : msgExts) {
                try {
                    // 根据消息类型校验消息
                    if (!MessageTypeValidator.validateMessage(messageType, msg)) {
                        log.error("消息校验失败，跳过该消息, msgId: {}, topic: {}, messageType: {}",
                                msg.getMsgId(), msg.getTopic(), messageType);

                        // 校验失败，根据配置决定是否重试
                        if (listener.throwException()) {
                            return ConsumeConcurrentlyStatus.RECONSUME_LATER;
                        }
                        // 不抛出异常则跳过该消息，继续处理下一条
                        continue;
                    }

                    // 反序列化消息为具体的子类类型
                    T message = deserializeMessage(msg);

                    // 调用监听器的 dispatchMessage 方法
                    listener.dispatchMessage(message);

                } catch (Exception e) {
                    log.error("处理消息失败, msgId: {}, topic: {}, tags: {}",
                            msg.getMsgId(),
                            msg.getTopic(),
                            msg.getTags(),
                            e);

                    // 根据配置决定是重新消费还是标记为成功
                    // 如果 listener.throwException() 返回 true，则返回 RECONSUME_LATER
                    // 否则返回 CONSUME_SUCCESS（消息会被 ACK）
                    if (listener.throwException()) {
                        return ConsumeConcurrentlyStatus.RECONSUME_LATER;
                    }
                }
            }

            // 所有消息都处理成功
            return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;

        } catch (Exception e) {
            log.error("消费消息发生异常", e);
            return ConsumeConcurrentlyStatus.RECONSUME_LATER;
        }
    }

    /**
     * 反序列化消息
     *
     * @param msg RocketMQ 原始消息
     * @return 业务消息对象（具体的子类类型）
     */
    private T deserializeMessage(MessageExt msg) {
        try {
            String body = new String(msg.getBody(), StandardCharsets.UTF_8);
            log.debug("收到消息: msgId={}, body={}", msg.getMsgId(), body);

            // 使用 FastJSON 反序列化为具体的消息子类
            T message = JSON.parseObject(body, messageClass);

            // 设置 RocketMQ 的消息 ID 作为 key（如果业务代码没有设置）
            if (message.getKey() == null || message.getKey().isEmpty()) {
                message.setKey(msg.getMsgId());
            }

            return message;

        } catch (Exception e) {
            log.error("反序列化消息失败, msgId: {}", msg.getMsgId(), e);
            throw new RuntimeException("反序列化消息失败", e);
        }
    }

    /**
     * 获取监听器
     */
    public RocketMQMessageListener<?> getListener() {
        return listener;
    }

}
