package io.adana.infinite.common.distributed.msg.rocketmq.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RocketmqProducer {

    private final RocketMQTemplate mqTemplate;

    /**
     * 发送同步消息
     *
     * @param topic 队列名
     * @param msg 消息内容
     */
    public <T> void sendMessageSync(String topic, Message<T> msg) {
        mqTemplate.convertAndSend(topic, msg);
    }

    /**
     * 批量发送同步消息
     *
     * @param topic 队列名
     * @param msgs 消息内容列表
     * @param <T> 泛型
     */
    public <T> void sendMessageSync(String topic, List<Message<T>> msgs) {
        mqTemplate.convertAndSend(topic, msgs);
    }

    public void sendMessageAsync(String topic, Object msg) {
        mqTemplate.asyncSend(topic, MessageBuilder.withPayload(msg).build(), new SendCallback() {
            @Override
            public void onSuccess(SendResult sendResult) {

            }

            @Override
            public void onException(Throwable throwable) {
                log.error("send message errors: ", throwable);
            }
        });
    }
}
